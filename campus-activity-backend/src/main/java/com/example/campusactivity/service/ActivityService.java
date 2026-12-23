package com.example.campusactivity.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.campusactivity.aspect.AuditLog;
import com.example.campusactivity.common.Constants;
import com.example.campusactivity.common.PageResult;
import com.example.campusactivity.dto.ActivityCancelRequest;
import com.example.campusactivity.dto.ActivityQuery;
import com.example.campusactivity.dto.ActivitySaveRequest;
import com.example.campusactivity.entity.Activity;
import com.example.campusactivity.entity.ActivityCategory;
import com.example.campusactivity.entity.ActivityCheckin;
import com.example.campusactivity.entity.ActivityRegistration;
import com.example.campusactivity.entity.User;
import com.example.campusactivity.exception.BusinessException;
import com.example.campusactivity.mapper.ActivityCategoryMapper;
import com.example.campusactivity.mapper.ActivityCheckinMapper;
import com.example.campusactivity.mapper.ActivityFavoriteMapper;
import com.example.campusactivity.mapper.ActivityMapper;
import com.example.campusactivity.mapper.ActivityRegistrationMapper;
import com.example.campusactivity.mapper.UserMapper;
import com.example.campusactivity.security.LoginUser;
import com.example.campusactivity.security.SecurityUtils;
import com.example.campusactivity.vo.ActivityVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class ActivityService {

    private static final DateTimeFormatter TIME_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
    private static final Set<String> ACTIVITY_STATUSES = Set.of(
            Constants.ActivityStatus.REGISTRATION,
            Constants.ActivityStatus.ONGOING,
            Constants.ActivityStatus.ENDED,
            Constants.ActivityStatus.CANCELED
    );

    private final ActivityMapper activityMapper;
    private final ActivityCategoryMapper categoryMapper;
    private final UserMapper userMapper;
    private final ActivityRegistrationMapper registrationMapper;
    private final ActivityFavoriteMapper favoriteMapper;
    private final ActivityCheckinMapper checkinMapper;
    private final NotificationService notificationService;
    private final FileStorageService fileStorageService;

    public void refreshStatuses() {
        activityMapper.refreshEnded();
        activityMapper.refreshOngoing();
    }

    public PageResult<ActivityVO> pageActivities(ActivityQuery query, boolean mine) {
        LoginUser current = SecurityUtils.requireUser();
        if (mine && !SecurityUtils.isOrganizer(current)) {
            throw new BusinessException(403, "只有活动组织者可以查看“我的活动”");
        }
        if (StringUtils.hasText(query.status()) && !ACTIVITY_STATUSES.contains(query.status())) {
            throw new BusinessException(400, "活动状态参数不正确");
        }
        refreshStatuses();
        long currentPage = query.page() <= 0 ? 1 : query.page();
        long pageSize = query.size() <= 0 ? 12 : Math.min(query.size(), 50);

        LambdaQueryWrapper<Activity> wrapper = new LambdaQueryWrapper<Activity>()
                .eq(mine, Activity::getOrganizerId, current.id())
                .eq(query.categoryId() != null, Activity::getCategoryId, query.categoryId())
                .eq(StringUtils.hasText(query.status()), Activity::getStatus, query.status())
                .and(StringUtils.hasText(query.keyword()), w -> w
                        .like(Activity::getTitle, query.keyword())
                        .or().like(Activity::getDescription, query.keyword())
                        .or().like(Activity::getLocation, query.keyword()))
                .orderByDesc(Activity::getStartTime);
        Page<Activity> result = activityMapper.selectPage(new Page<>(currentPage, pageSize), wrapper);
        List<ActivityVO> records = new ArrayList<>();
        for (Activity activity : result.getRecords()) {
            records.add(toVO(activity, current));
        }
        return PageResult.of(result, records);
    }

    public ActivityVO detail(Long id) {
        LoginUser current = SecurityUtils.requireUser();
        refreshStatuses();
        Activity activity = activityMapper.selectById(id);
        if (activity == null) {
            throw new BusinessException(404, "活动不存在");
        }
        return toVO(activity, current);
    }

    @Transactional
    @AuditLog(module = "活动", action = "发布活动")
    public ActivityVO create(ActivitySaveRequest request) {
        LoginUser current = SecurityUtils.requireUser();
        if (!SecurityUtils.isOrganizer(current)) {
            throw new BusinessException(403, "只有活动组织者可以发布活动");
        }
        validateActivity(request, true, null);
        Activity activity = new Activity();
        activity.setOrganizerId(current.id());
        activity.setStatus(Constants.ActivityStatus.REGISTRATION);
        applyActivity(activity, request);
        activityMapper.insert(activity);
        return toVO(activityMapper.selectById(activity.getId()), current);
    }

    @Transactional
    @AuditLog(module = "活动", action = "编辑活动")
    public ActivityVO update(Long id, ActivitySaveRequest request) {
        LoginUser current = SecurityUtils.requireUser();
        if (!SecurityUtils.isOrganizer(current)) {
            throw new BusinessException(403, "只有活动组织者可以编辑活动");
        }
        refreshStatuses();
        Activity activity = activityMapper.selectById(id);
        if (activity == null) {
            throw new BusinessException(404, "活动不存在");
        }
        if (!current.id().equals(activity.getOrganizerId())) {
            throw new BusinessException(403, "只能编辑自己发布的活动");
        }
        if (Constants.ActivityStatus.CANCELED.equals(activity.getStatus())) {
            throw new BusinessException(409, "已取消的活动不能编辑");
        }
        if (Constants.ActivityStatus.ENDED.equals(activity.getStatus())) {
            throw new BusinessException(400, "已结束的活动不能编辑");
        }

        boolean started = !LocalDateTime.now().isBefore(activity.getStartTime());
        if (started) {
            boolean changedKeyFields = !Objects.equals(activity.getTitle(), request.title().trim())
                    || !Objects.equals(activity.getCategoryId(), request.categoryId())
                    || !Objects.equals(activity.getLocation(), request.location().trim())
                    || !Objects.equals(activity.getStartTime(), request.startTime())
                    || !Objects.equals(activity.getEndTime(), request.endTime())
                    || !Objects.equals(activity.getCapacity(), request.capacity())
                    || !Objects.equals(activity.getCoverUrl(), trimToNull(request.coverUrl()));
            if (changedKeyFields) {
                throw new BusinessException(400, "活动开始后只能修改补充说明");
            }
            activity.setDescription(request.description().trim());
            activityMapper.updateById(activity);
            return toVO(activityMapper.selectById(id), current);
        }

        validateActivity(request, false, activity.getCategoryId());
        long occupied = registrationMapper.countOccupied(id);
        if (request.capacity() < occupied) {
            throw new BusinessException(400, "报名限额不能小于当前待审核与已通过人数之和");
        }
        LocalDateTime oldStart = activity.getStartTime();
        LocalDateTime oldEnd = activity.getEndTime();
        String oldLocation = activity.getLocation();
        applyActivity(activity, request);
        activityMapper.updateById(activity);

        if (!Objects.equals(oldStart, activity.getStartTime())
                || !Objects.equals(oldEnd, activity.getEndTime())
                || !Objects.equals(oldLocation, activity.getLocation())) {
            notifyActivityChanged(activity);
        }
        return toVO(activityMapper.selectById(id), current);
    }

    @Transactional
    @AuditLog(module = "活动", action = "取消活动")
    public ActivityVO cancel(Long id, ActivityCancelRequest request) {
        LoginUser current = SecurityUtils.requireUser();
        refreshStatuses();
        Activity activity = activityMapper.selectById(id);
        if (activity == null) {
            throw new BusinessException(404, "活动不存在");
        }
        if (Constants.ActivityStatus.CANCELED.equals(activity.getStatus())) {
            throw new BusinessException(409, "活动已经取消");
        }
        if (!SecurityUtils.isAdmin(current)) {
            if (!current.id().equals(activity.getOrganizerId())) {
                throw new BusinessException(403, "只能取消自己组织的活动");
            }
            if (Constants.ActivityStatus.ENDED.equals(activity.getStatus())) {
                throw new BusinessException(400, "已结束的活动不能由组织者取消");
            }
        }

        List<ActivityRegistration> activeRegistrations = registrationMapper.selectList(
                new LambdaQueryWrapper<ActivityRegistration>()
                        .eq(ActivityRegistration::getActivityId, id)
                        .in(ActivityRegistration::getStatus,
                                Constants.RegistrationStatus.PENDING,
                                Constants.RegistrationStatus.APPROVED));
        activity.setStatus(Constants.ActivityStatus.CANCELED);
        activity.setCancelReason(request.reason().trim());
        activityMapper.updateById(activity);
        activityMapper.clearCheckinCode(id);
        checkinMapper.delete(new LambdaQueryWrapper<ActivityCheckin>()
                .eq(ActivityCheckin::getActivityId, id));

        for (ActivityRegistration registration : activeRegistrations) {
            registration.setStatus(Constants.RegistrationStatus.CANCELED);
            registrationMapper.updateById(registration);
            notificationService.create(
                    registration.getUserId(),
                    Constants.NotificationType.ACTIVITY_CANCELED,
                    "活动已取消",
                    "你报名的活动《" + activity.getTitle() + "》已取消，原因：" + request.reason().trim(),
                    id,
                    id,
                    null
            );
        }
        if (!current.id().equals(activity.getOrganizerId())) {
            notificationService.create(
                    activity.getOrganizerId(),
                    Constants.NotificationType.ACTIVITY_CANCELED,
                    "活动已被管理员取消",
                    "你发布的活动《" + activity.getTitle() + "》已被管理员取消，原因：" + request.reason().trim(),
                    id,
                    id,
                    null
            );
        }
        return toVO(activityMapper.selectById(id), current);
    }

    public List<ActivityCategory> listEnabledCategories() {
        return categoryMapper.selectList(new LambdaQueryWrapper<ActivityCategory>()
                .eq(ActivityCategory::getEnabled, true)
                .orderByAsc(ActivityCategory::getSortOrder)
                .orderByAsc(ActivityCategory::getId));
    }

    @AuditLog(module = "活动", action = "上传活动封面")
    public String uploadCover(MultipartFile file) {
        LoginUser current = SecurityUtils.requireUser();
        if (!SecurityUtils.isOrganizer(current)) {
            throw new BusinessException(403, "只有活动组织者可以上传活动封面");
        }
        return fileStorageService.storeCover(file);
    }

    public PageResult<ActivityVO> favoritePage(long page, long size) {
        LoginUser current = SecurityUtils.requireUser();
        if (SecurityUtils.isAdmin(current)) {
            throw new BusinessException(403, "管理员不参与活动收藏");
        }
        long currentPage = page <= 0 ? 1 : page;
        long pageSize = size <= 0 ? 12 : Math.min(size, 50);
        Page<com.example.campusactivity.entity.ActivityFavorite> result = favoriteMapper.selectPage(
                new Page<>(currentPage, pageSize),
                new LambdaQueryWrapper<com.example.campusactivity.entity.ActivityFavorite>()
                        .eq(com.example.campusactivity.entity.ActivityFavorite::getUserId, current.id())
                        .orderByDesc(com.example.campusactivity.entity.ActivityFavorite::getCreatedAt));
        List<ActivityVO> records = new ArrayList<>();
        for (com.example.campusactivity.entity.ActivityFavorite favorite : result.getRecords()) {
            Activity activity = activityMapper.selectById(favorite.getActivityId());
            if (activity != null) {
                records.add(toVO(activity, current));
            }
        }
        return PageResult.of(result, records);
    }

    @Transactional
    public void addFavorite(Long activityId) {
        LoginUser current = SecurityUtils.requireUser();
        if (SecurityUtils.isAdmin(current)) {
            throw new BusinessException(403, "管理员不参与活动收藏");
        }
        if (activityMapper.selectById(activityId) == null) {
            throw new BusinessException(404, "活动不存在");
        }
        Long exists = favoriteMapper.selectCount(new LambdaQueryWrapper<com.example.campusactivity.entity.ActivityFavorite>()
                .eq(com.example.campusactivity.entity.ActivityFavorite::getUserId, current.id())
                .eq(com.example.campusactivity.entity.ActivityFavorite::getActivityId, activityId));
        if (exists != null && exists > 0) {
            return;
        }
        com.example.campusactivity.entity.ActivityFavorite favorite = new com.example.campusactivity.entity.ActivityFavorite();
        favorite.setUserId(current.id());
        favorite.setActivityId(activityId);
        favoriteMapper.insert(favorite);
    }

    @Transactional
    public void removeFavorite(Long activityId) {
        LoginUser current = SecurityUtils.requireUser();
        if (SecurityUtils.isAdmin(current)) {
            throw new BusinessException(403, "管理员不参与活动收藏");
        }
        favoriteMapper.delete(new LambdaQueryWrapper<com.example.campusactivity.entity.ActivityFavorite>()
                .eq(com.example.campusactivity.entity.ActivityFavorite::getUserId, current.id())
                .eq(com.example.campusactivity.entity.ActivityFavorite::getActivityId, activityId));
    }

    private void notifyActivityChanged(Activity activity) {
        List<ActivityRegistration> affected = registrationMapper.selectList(
                new LambdaQueryWrapper<ActivityRegistration>()
                        .eq(ActivityRegistration::getActivityId, activity.getId())
                        .in(ActivityRegistration::getStatus,
                                Constants.RegistrationStatus.PENDING,
                                Constants.RegistrationStatus.APPROVED));
        for (ActivityRegistration registration : affected) {
            notificationService.create(
                    registration.getUserId(),
                    Constants.NotificationType.ACTIVITY_CHANGED,
                    "活动信息变更",
                    "你报名的活动《" + activity.getTitle() + "》时间或地点已调整："
                            + activity.getStartTime().format(TIME_FORMATTER) + " 至 "
                            + activity.getEndTime().format(TIME_FORMATTER) + "，地点：" + activity.getLocation(),
                    activity.getId(),
                    activity.getId(),
                    null
            );
        }
    }

    private void applyActivity(Activity activity, ActivitySaveRequest request) {
        activity.setTitle(request.title().trim());
        activity.setCategoryId(request.categoryId());
        activity.setDescription(request.description().trim());
        activity.setLocation(request.location().trim());
        activity.setCoverUrl(trimToNull(request.coverUrl()));
        activity.setStartTime(request.startTime());
        activity.setEndTime(request.endTime());
        activity.setCapacity(request.capacity());
    }

    private void validateActivity(ActivitySaveRequest request, boolean creating, Long currentCategoryId) {
        ActivityCategory category = categoryMapper.selectById(request.categoryId());
        boolean keepsCurrentCategory = !creating && Objects.equals(currentCategoryId, request.categoryId());
        if (category == null || (!keepsCurrentCategory && !Boolean.TRUE.equals(category.getEnabled()))) {
            throw new BusinessException(400, "活动分类不存在或已停用");
        }
        if (!request.startTime().isBefore(request.endTime())) {
            throw new BusinessException(400, "开始时间必须早于结束时间");
        }
        if (creating && !request.startTime().isAfter(LocalDateTime.now())) {
            throw new BusinessException(400, "发布活动时开始时间必须晚于当前时间");
        }
        if (!creating && !request.startTime().isAfter(LocalDateTime.now())) {
            throw new BusinessException(400, "活动开始时间必须晚于当前时间");
        }
    }

    private ActivityVO toVO(Activity activity, LoginUser current) {
        ActivityCategory category = categoryMapper.selectById(activity.getCategoryId());
        User organizer = userMapper.selectById(activity.getOrganizerId());
        long approved = registrationMapper.countByActivityAndStatus(activity.getId(), Constants.RegistrationStatus.APPROVED);
        long pending = registrationMapper.countByActivityAndStatus(activity.getId(), Constants.RegistrationStatus.PENDING);
        long occupied = approved + pending;
        boolean favorite = false;
        String myRegistrationStatus = null;
        Long myRegistrationId = null;
        String myCheckinStatus = null;
        if (current != null) {
            if (!SecurityUtils.isAdmin(current)) {
                Long favoriteCount = favoriteMapper.selectCount(new LambdaQueryWrapper<com.example.campusactivity.entity.ActivityFavorite>()
                        .eq(com.example.campusactivity.entity.ActivityFavorite::getUserId, current.id())
                        .eq(com.example.campusactivity.entity.ActivityFavorite::getActivityId, activity.getId()));
                favorite = favoriteCount != null && favoriteCount > 0;
                ActivityRegistration registration = registrationMapper.selectByActivityAndUser(activity.getId(), current.id());
                if (registration != null) {
                    myRegistrationStatus = registration.getStatus();
                    myRegistrationId = registration.getId();
                    ActivityCheckin checkin = checkinMapper.selectByRegistrationId(registration.getId());
                    myCheckinStatus = checkin == null ? "NOT_CHECKED_IN" : checkin.getStatus();
                }
            }
        }
        boolean canManage = current != null && (SecurityUtils.isAdmin(current)
                || (SecurityUtils.isOrganizer(current) && current.id().equals(activity.getOrganizerId())));
        return new ActivityVO(
                activity.getId(),
                activity.getTitle(),
                activity.getCategoryId(),
                category == null ? null : category.getName(),
                activity.getOrganizerId(),
                organizer == null ? null : organizer.getRealName(),
                activity.getDescription(),
                activity.getLocation(),
                activity.getCoverUrl(),
                activity.getStartTime(),
                activity.getEndTime(),
                activity.getCapacity(),
                activity.getStatus(),
                activity.getCancelReason(),
                approved,
                pending,
                occupied,
                Math.max(0, activity.getCapacity() - occupied),
                favorite,
                myRegistrationStatus,
                myRegistrationId,
                myCheckinStatus,
                canManage,
                activity.getCreatedAt()
        );
    }

    private String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
