package com.example.campusactivity.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.campusactivity.aspect.AuditLog;
import com.example.campusactivity.common.Constants;
import com.example.campusactivity.common.PageResult;
import com.example.campusactivity.dto.ActivityQuery;
import com.example.campusactivity.dto.ProfileUpdateRequest;
import com.example.campusactivity.entity.Activity;
import com.example.campusactivity.entity.ActivityFavorite;
import com.example.campusactivity.entity.ActivityRegistration;
import com.example.campusactivity.entity.Notification;
import com.example.campusactivity.entity.User;
import com.example.campusactivity.exception.BusinessException;
import com.example.campusactivity.mapper.ActivityCheckinMapper;
import com.example.campusactivity.mapper.ActivityFavoriteMapper;
import com.example.campusactivity.mapper.ActivityMapper;
import com.example.campusactivity.mapper.ActivityRegistrationMapper;
import com.example.campusactivity.mapper.NotificationMapper;
import com.example.campusactivity.mapper.UserMapper;
import com.example.campusactivity.security.LoginUser;
import com.example.campusactivity.security.SecurityUtils;
import com.example.campusactivity.vo.ActivityVO;
import com.example.campusactivity.vo.ProfileOverviewVO;
import com.example.campusactivity.vo.RegistrationVO;
import com.example.campusactivity.vo.UserVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

@Service
@RequiredArgsConstructor
public class ProfileService {

    private final UserMapper userMapper;
    private final ActivityFavoriteMapper favoriteMapper;
    private final ActivityMapper activityMapper;
    private final ActivityRegistrationMapper registrationMapper;
    private final ActivityCheckinMapper checkinMapper;
    private final NotificationMapper notificationMapper;
    private final ActivityService activityService;
    private final RegistrationService registrationService;
    private final FileStorageService fileStorageService;

    public UserVO getProfile() {
        LoginUser current = SecurityUtils.requireUser();
        return UserVO.from(requireUser(current.id()));
    }

    @Transactional
    @AuditLog(module = "个人中心", action = "修改个人资料")
    public UserVO updateProfile(ProfileUpdateRequest request) {
        LoginUser current = SecurityUtils.requireUser();
        User user = requireUser(current.id());
        user.setRealName(request.realName().trim());
        user.setCollegeClub(trimToNull(request.collegeClub()));
        user.setContact(request.contact().trim());
        userMapper.updateById(user);
        return UserVO.from(user);
    }

    @Transactional
    @AuditLog(module = "个人中心", action = "上传头像")
    public UserVO uploadAvatar(MultipartFile file) {
        LoginUser current = SecurityUtils.requireUser();
        User user = requireUser(current.id());
        user.setAvatarUrl(fileStorageService.storeAvatar(file));
        userMapper.updateById(user);
        return UserVO.from(user);
    }

    public ProfileOverviewVO overview() {
        LoginUser current = SecurityUtils.requireUser();
        User user = requireUser(current.id());
        Long registrationCount = registrationMapper.selectCount(new LambdaQueryWrapper<ActivityRegistration>()
                .eq(ActivityRegistration::getUserId, current.id()));
        long checkinCount = checkinMapper.countCheckedInByUser(current.id());
        Long favoriteCount = favoriteMapper.selectCount(new LambdaQueryWrapper<ActivityFavorite>()
                .eq(ActivityFavorite::getUserId, current.id()));
        Long unreadCount = notificationMapper.selectCount(new LambdaQueryWrapper<Notification>()
                .eq(Notification::getUserId, current.id())
                .eq(Notification::getReadFlag, false));
        long published = 0L;
        if (Constants.Role.ORGANIZER.equals(user.getRole())) {
            Long count = activityMapper.selectCount(new LambdaQueryWrapper<Activity>()
                    .eq(Activity::getOrganizerId, current.id()));
            published = count == null ? 0L : count;
        }
        return new ProfileOverviewVO(
                registrationCount == null ? 0L : registrationCount,
                checkinCount,
                favoriteCount == null ? 0L : favoriteCount,
                unreadCount == null ? 0L : unreadCount,
                published
        );
    }

    public PageResult<RegistrationVO> registrations(String status, long page, long size) {
        return registrationService.pageMy(status, page <= 0 ? 1 : page, size <= 0 ? 10 : Math.min(size, 50));
    }

    public PageResult<ActivityVO> activities(ActivityQuery query) {
        return activityService.pageActivities(query, true);
    }

    public PageResult<ActivityVO> favorites(long page, long size) {
        return activityService.favoritePage(page, size);
    }

    public void addFavorite(Long activityId) {
        activityService.addFavorite(activityId);
    }

    public void removeFavorite(Long activityId) {
        activityService.removeFavorite(activityId);
    }

    private User requireUser(Long userId) {
        User user = userMapper.selectById(userId);
        if (user == null) {
            throw new BusinessException(401, "用户不存在或登录已过期");
        }
        return user;
    }

    private String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
