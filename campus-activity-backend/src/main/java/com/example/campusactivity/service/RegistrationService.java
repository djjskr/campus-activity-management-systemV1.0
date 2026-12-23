package com.example.campusactivity.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.campusactivity.aspect.AuditLog;
import com.example.campusactivity.common.Constants;
import com.example.campusactivity.common.PageResult;
import com.example.campusactivity.dto.RegistrationRequest;
import com.example.campusactivity.dto.RegistrationReviewRequest;
import com.example.campusactivity.entity.Activity;
import com.example.campusactivity.entity.ActivityCheckin;
import com.example.campusactivity.entity.ActivityRegistration;
import com.example.campusactivity.entity.User;
import com.example.campusactivity.exception.BusinessException;
import com.example.campusactivity.mapper.ActivityCheckinMapper;
import com.example.campusactivity.mapper.ActivityMapper;
import com.example.campusactivity.mapper.ActivityRegistrationMapper;
import com.example.campusactivity.mapper.UserMapper;
import com.example.campusactivity.security.LoginUser;
import com.example.campusactivity.security.SecurityUtils;
import com.example.campusactivity.vo.RegistrationResultVO;
import com.example.campusactivity.vo.RegistrationStatsVO;
import com.example.campusactivity.vo.RegistrationVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
public class RegistrationService {

    private final ActivityMapper activityMapper;
    private final ActivityRegistrationMapper registrationMapper;
    private final ActivityCheckinMapper checkinMapper;
    private final UserMapper userMapper;
    private final NotificationService notificationService;

    @Transactional
    @AuditLog(module = "报名", action = "提交报名")
    public RegistrationResultVO register(Long activityId, RegistrationRequest request) {
        LoginUser current = SecurityUtils.requireUser();
        if (SecurityUtils.isAdmin(current)) {
            throw new BusinessException(400, "管理员不参与活动报名");
        }
        Activity activity = activityMapper.selectByIdForUpdate(activityId);
        if (activity == null) {
            throw new BusinessException(404, "活动不存在");
        }
        synchronizeActivityStatus(activity);
        if (!Constants.ActivityStatus.REGISTRATION.equals(activity.getStatus())) {
            throw new BusinessException(409, "当前活动不在报名中，无法提交报名");
        }
        if (SecurityUtils.isOrganizer(current) && current.id().equals(activity.getOrganizerId())) {
            throw new BusinessException(400, "活动组织者不能报名自己创建的活动");
        }
        ActivityRegistration registration = registrationMapper.selectByActivityAndUser(activityId, current.id());
        if (registration != null) {
            if (Constants.RegistrationStatus.REJECTED.equals(registration.getStatus())) {
                throw new BusinessException(409, "该报名审核未通过，不能再次报名");
            }
            if (!Constants.RegistrationStatus.CANCELED.equals(registration.getStatus())) {
                throw new BusinessException(409, "你已报名该活动，不能重复报名");
            }
        }
        long occupied = registrationMapper.countOccupied(activityId);
        if (occupied >= activity.getCapacity()) {
            throw new BusinessException(409, "名额已满，无法报名");
        }

        if (registration != null) {
            registration.setStatus(Constants.RegistrationStatus.PENDING);
            registration.setContact(request.contact().trim());
            registration.setRemark(trimToNull(request.remark()));
            registration.setRejectReason(null);
            registrationMapper.updateById(registration);
        } else {
            User user = userMapper.selectById(current.id());
            if (user == null) {
                throw new BusinessException(401, "用户不存在或登录已过期");
            }
            registration = new ActivityRegistration();
            registration.setActivityId(activityId);
            registration.setUserId(current.id());
            registration.setSignName(user.getRealName());
            registration.setStudentId(user.getStudentId());
            registration.setContact(request.contact().trim());
            registration.setRemark(trimToNull(request.remark()));
            registration.setStatus(Constants.RegistrationStatus.PENDING);
            registrationMapper.insert(registration);
        }

        notificationService.create(
                activity.getOrganizerId(),
                Constants.NotificationType.REGISTRATION_NEW,
                "收到新的报名申请",
                "活动《" + activity.getTitle() + "》收到一条新报名，请及时审核。",
                activityId,
                registration.getId(),
                null
        );
        return new RegistrationResultVO(registration.getId(), registration.getStatus(), "报名申请已提交，等待组织者审核");
    }

    @Transactional
    @AuditLog(module = "报名", action = "取消报名")
    public void cancel(Long registrationId) {
        LoginUser current = SecurityUtils.requireUser();
        ActivityRegistration registration = registrationMapper.selectById(registrationId);
        if (registration == null) {
            throw new BusinessException(404, "报名记录不存在");
        }
        if (!current.id().equals(registration.getUserId())) {
            throw new BusinessException(403, "不能取消他人的报名");
        }
        if (!Constants.RegistrationStatus.PENDING.equals(registration.getStatus())
                && !Constants.RegistrationStatus.APPROVED.equals(registration.getStatus())) {
            throw new BusinessException(400, "当前报名状态不允许取消");
        }
        Activity activity = activityMapper.selectById(registration.getActivityId());
        if (activity == null) {
            throw new BusinessException(404, "活动不存在");
        }
        if (Constants.ActivityStatus.CANCELED.equals(activity.getStatus())) {
            throw new BusinessException(409, "活动已取消，报名已自动失效");
        }
        if (!LocalDateTime.now().isBefore(activity.getStartTime())) {
            throw new BusinessException(400, "活动开始后不能取消报名");
        }
        registration.setStatus(Constants.RegistrationStatus.CANCELED);
        registrationMapper.updateById(registration);
        notificationService.create(
                activity.getOrganizerId(),
                Constants.NotificationType.REGISTRATION_CANCELED,
                "有学生取消报名",
                "活动《" + activity.getTitle() + "》有一名学生取消了报名，名额已释放。",
                activity.getId(),
                registration.getId(),
                null
        );
    }

    @Transactional
    @AuditLog(module = "报名", action = "审核报名")
    public RegistrationVO review(Long registrationId, RegistrationReviewRequest request) {
        LoginUser current = SecurityUtils.requireUser();
        ActivityRegistration registration = registrationMapper.selectById(registrationId);
        if (registration == null) {
            throw new BusinessException(404, "报名记录不存在");
        }
        Activity activity = activityMapper.selectById(registration.getActivityId());
        if (activity == null) {
            throw new BusinessException(404, "活动不存在");
        }
        if (!SecurityUtils.isAdmin(current) && !current.id().equals(activity.getOrganizerId())) {
            throw new BusinessException(403, "只能审核自己组织的活动报名");
        }
        if (!Constants.RegistrationStatus.PENDING.equals(registration.getStatus())) {
            throw new BusinessException(409, "只有待审核的报名可以审核");
        }
        if (Constants.ActivityStatus.CANCELED.equals(activity.getStatus())) {
            throw new BusinessException(409, "活动已取消，不能审核报名");
        }
        if (Constants.ActivityStatus.ENDED.equals(activity.getStatus())
                || !LocalDateTime.now().isBefore(activity.getEndTime())) {
            throw new BusinessException(409, "活动已结束，不能审核报名");
        }
        boolean approved = Constants.RegistrationStatus.APPROVED.equals(request.status());
        if (!approved && !StringUtils.hasText(request.rejectReason())) {
            throw new BusinessException(400, "拒绝报名时必须填写原因");
        }
        if (approved && registrationMapper.countOccupied(activity.getId()) > activity.getCapacity()) {
            throw new BusinessException(409, "当前报名人数已超过活动限额");
        }
        registration.setStatus(request.status());
        if (approved) {
            registration.setRejectReason(null);
            notificationService.create(
                    registration.getUserId(),
                    Constants.NotificationType.REGISTRATION_APPROVED,
                    "报名审核通过",
                    "你报名的活动《" + activity.getTitle() + "》已审核通过，请留意活动时间与地点。",
                    activity.getId(),
                    registration.getId(),
                    null
            );
        } else {
            registration.setRejectReason(request.rejectReason().trim());
            notificationService.create(
                    registration.getUserId(),
                    Constants.NotificationType.REGISTRATION_REJECTED,
                    "报名未通过审核",
                    "你报名的活动《" + activity.getTitle() + "》未通过审核，原因：" + request.rejectReason().trim(),
                    activity.getId(),
                    registration.getId(),
                    null
            );
        }
        registrationMapper.updateById(registration);
        ActivityCheckin checkin = checkinMapper.selectByRegistrationId(registrationId);
        return toVO(registrationMapper.selectById(registrationId), activity, checkin);
    }

    public PageResult<RegistrationVO> pageByActivity(Long activityId, String status, String keyword,
                                                     long page, long size) {
        LoginUser current = SecurityUtils.requireUser();
        Activity activity = activityMapper.selectById(activityId);
        if (activity == null) {
            throw new BusinessException(404, "活动不存在");
        }
        if (!SecurityUtils.isAdmin(current) && !current.id().equals(activity.getOrganizerId())) {
            throw new BusinessException(403, "只能查看自己组织的活动报名名单");
        }
        LambdaQueryWrapper<ActivityRegistration> wrapper = new LambdaQueryWrapper<ActivityRegistration>()
                .eq(ActivityRegistration::getActivityId, activityId)
                .eq(StringUtils.hasText(status), ActivityRegistration::getStatus, status)
                .and(StringUtils.hasText(keyword), w -> w
                        .like(ActivityRegistration::getSignName, keyword)
                        .or().like(ActivityRegistration::getStudentId, keyword)
                        .or().like(ActivityRegistration::getContact, keyword))
                .orderByDesc(ActivityRegistration::getCreatedAt);
        Page<ActivityRegistration> result = registrationMapper.selectPage(new Page<>(page, size), wrapper);
        List<RegistrationVO> records = new ArrayList<>();
        for (ActivityRegistration registration : result.getRecords()) {
            ActivityCheckin checkin = checkinMapper.selectByRegistrationId(registration.getId());
            records.add(toVO(registration, activity, checkin));
        }
        return PageResult.of(result, records);
    }

    public PageResult<RegistrationVO> pageMy(String status, long page, long size) {
        LoginUser current = SecurityUtils.requireUser();
        LambdaQueryWrapper<ActivityRegistration> wrapper = new LambdaQueryWrapper<ActivityRegistration>()
                .eq(ActivityRegistration::getUserId, current.id())
                .eq(StringUtils.hasText(status), ActivityRegistration::getStatus, status)
                .orderByDesc(ActivityRegistration::getCreatedAt);
        Page<ActivityRegistration> result = registrationMapper.selectPage(new Page<>(page, size), wrapper);
        List<RegistrationVO> records = new ArrayList<>();
        for (ActivityRegistration registration : result.getRecords()) {
            Activity activity = activityMapper.selectById(registration.getActivityId());
            ActivityCheckin checkin = checkinMapper.selectByRegistrationId(registration.getId());
            records.add(toVO(registration, activity, checkin));
        }
        return PageResult.of(result, records);
    }

    public List<RegistrationVO> listAllByActivity(Long activityId, String status, String keyword) {
        LoginUser current = SecurityUtils.requireUser();
        Activity activity = activityMapper.selectById(activityId);
        if (activity == null) {
            throw new BusinessException(404, "活动不存在");
        }
        if (!SecurityUtils.isAdmin(current) && !current.id().equals(activity.getOrganizerId())) {
            throw new BusinessException(403, "只能导出自己组织的活动报名名单");
        }
        LambdaQueryWrapper<ActivityRegistration> wrapper = new LambdaQueryWrapper<ActivityRegistration>()
                .eq(ActivityRegistration::getActivityId, activityId)
                .eq(StringUtils.hasText(status), ActivityRegistration::getStatus, status)
                .and(StringUtils.hasText(keyword), w -> w
                        .like(ActivityRegistration::getSignName, keyword)
                        .or().like(ActivityRegistration::getStudentId, keyword)
                        .or().like(ActivityRegistration::getContact, keyword))
                .orderByDesc(ActivityRegistration::getCreatedAt);
        List<RegistrationVO> records = new ArrayList<>();
        for (ActivityRegistration registration : registrationMapper.selectList(wrapper)) {
            ActivityCheckin checkin = checkinMapper.selectByRegistrationId(registration.getId());
            records.add(toVO(registration, activity, checkin));
        }
        return records;
    }

    public RegistrationStatsVO stats(Long activityId) {
        LoginUser current = SecurityUtils.requireUser();
        Activity activity = activityMapper.selectById(activityId);
        if (activity == null) {
            throw new BusinessException(404, "活动不存在");
        }
        if (!SecurityUtils.isAdmin(current) && !current.id().equals(activity.getOrganizerId())) {
            throw new BusinessException(403, "只能查看自己组织的活动报名统计");
        }
        long pending = registrationMapper.countByActivityAndStatus(activityId, Constants.RegistrationStatus.PENDING);
        long approved = registrationMapper.countByActivityAndStatus(activityId, Constants.RegistrationStatus.APPROVED);
        long rejected = registrationMapper.countByActivityAndStatus(activityId, Constants.RegistrationStatus.REJECTED);
        long canceled = registrationMapper.countByActivityAndStatus(activityId, Constants.RegistrationStatus.CANCELED);
        long checkedIn = checkinMapper.countByActivityAndStatus(activityId, Constants.CheckinStatus.CHECKED_IN);
        long occupied = pending + approved;
        return new RegistrationStatsVO(activity.getCapacity(), pending, approved, rejected, canceled,
                occupied, Math.max(0, activity.getCapacity() - occupied), checkedIn);
    }

    private RegistrationVO toVO(ActivityRegistration registration, Activity activity, ActivityCheckin checkin) {
        return new RegistrationVO(
                registration.getId(),
                registration.getActivityId(),
                activity == null ? null : activity.getTitle(),
                activity == null ? null : activity.getStartTime(),
                activity == null ? null : activity.getEndTime(),
                activity == null ? null : activity.getLocation(),
                activity == null ? null : activity.getStatus(),
                registration.getUserId(),
                registration.getSignName(),
                registration.getStudentId(),
                registration.getContact(),
                registration.getRemark(),
                registration.getStatus(),
                registration.getRejectReason(),
                checkin == null ? "NOT_CHECKED_IN" : checkin.getStatus(),
                checkin == null ? null : checkin.getCheckinTime(),
                registration.getCreatedAt(),
                registration.getUpdatedAt()
        );
    }

    private void synchronizeActivityStatus(Activity activity) {
        if (Constants.ActivityStatus.CANCELED.equals(activity.getStatus())) {
            return;
        }
        LocalDateTime now = LocalDateTime.now();
        String newStatus = activity.getStatus();
        if (now.isBefore(activity.getStartTime())) {
            if (Constants.ActivityStatus.REGISTRATION.equals(newStatus)
                    || Constants.ActivityStatus.ONGOING.equals(newStatus)
                    || Constants.ActivityStatus.ENDED.equals(newStatus)) {
                newStatus = Constants.ActivityStatus.REGISTRATION;
            }
        } else if (now.isBefore(activity.getEndTime())) {
            newStatus = Constants.ActivityStatus.ONGOING;
        } else {
            newStatus = Constants.ActivityStatus.ENDED;
        }
        if (!newStatus.equals(activity.getStatus())) {
            activity.setStatus(newStatus);
            activityMapper.updateById(activity);
        }
    }

    private String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
