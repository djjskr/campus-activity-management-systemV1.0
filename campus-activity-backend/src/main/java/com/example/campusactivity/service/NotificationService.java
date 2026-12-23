package com.example.campusactivity.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.campusactivity.aspect.AuditLog;
import com.example.campusactivity.common.Constants;
import com.example.campusactivity.common.PageResult;
import com.example.campusactivity.entity.Activity;
import com.example.campusactivity.entity.Notification;
import com.example.campusactivity.exception.BusinessException;
import com.example.campusactivity.mapper.ActivityMapper;
import com.example.campusactivity.mapper.ActivityRegistrationMapper;
import com.example.campusactivity.mapper.NotificationMapper;
import com.example.campusactivity.security.LoginUser;
import com.example.campusactivity.security.SecurityUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

@Service
@RequiredArgsConstructor
public class NotificationService {

    private static final DateTimeFormatter TIME_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private final NotificationMapper notificationMapper;
    private final ActivityMapper activityMapper;
    private final ActivityRegistrationMapper registrationMapper;

    public Notification create(Long userId, String type, String title, String content,
                               Long activityId, Long bizId, String dedupKey) {
        if (userId == null) {
            return null;
        }
        if (StringUtils.hasText(dedupKey)) {
            Long exists = notificationMapper.selectCount(new LambdaQueryWrapper<Notification>()
                    .eq(Notification::getDedupKey, dedupKey));
            if (exists != null && exists > 0) {
                return null;
            }
        }
        Notification notification = new Notification();
        notification.setUserId(userId);
        notification.setType(type);
        notification.setTitle(title);
        notification.setContent(content);
        notification.setActivityId(activityId);
        notification.setBizId(bizId);
        notification.setReadFlag(false);
        notification.setDedupKey(dedupKey);
        notificationMapper.insert(notification);
        return notification;
    }

    public PageResult<Notification> pageMy(Long userId, Boolean readFlag, String type, long page, long size) {
        LambdaQueryWrapper<Notification> wrapper = new LambdaQueryWrapper<Notification>()
                .eq(Notification::getUserId, userId)
                .eq(readFlag != null, Notification::getReadFlag, readFlag)
                .eq(StringUtils.hasText(type), Notification::getType, type)
                .orderByDesc(Notification::getCreatedAt);
        Page<Notification> result = notificationMapper.selectPage(new Page<>(page, size), wrapper);
        return PageResult.of(result, result.getRecords());
    }

    public long unreadCount(Long userId) {
        Long count = notificationMapper.selectCount(new LambdaQueryWrapper<Notification>()
                .eq(Notification::getUserId, userId)
                .eq(Notification::getReadFlag, false));
        return count == null ? 0L : count;
    }

    public void markRead(Long userId, Long notificationId) {
        Notification notification = notificationMapper.selectById(notificationId);
        if (notification == null) {
            throw new BusinessException(404, "通知不存在");
        }
        if (!notification.getUserId().equals(userId)) {
            throw new BusinessException(403, "不能操作他人的通知");
        }
        notification.setReadFlag(true);
        notificationMapper.updateById(notification);
    }

    public void markAllRead(Long userId) {
        notificationMapper.update(null, new LambdaUpdateWrapper<Notification>()
                .eq(Notification::getUserId, userId)
                .eq(Notification::getReadFlag, false)
                .set(Notification::getReadFlag, true));
    }

    @AuditLog(module = "通知", action = "发送活动提醒")
    public int sendManualReminder(Long activityId) {
        LoginUser current = SecurityUtils.requireUser();
        Activity activity = activityMapper.selectById(activityId);
        if (activity == null) {
            throw new BusinessException(404, "活动不存在");
        }
        if (Constants.ActivityStatus.CANCELED.equals(activity.getStatus())) {
            throw new BusinessException(409, "活动已取消，不能发送提醒");
        }
        if (Constants.ActivityStatus.ENDED.equals(activity.getStatus())) {
            throw new BusinessException(409, "活动已结束，不能发送提醒");
        }
        if (!SecurityUtils.isAdmin(current) && !current.id().equals(activity.getOrganizerId())) {
            throw new BusinessException(403, "只能提醒自己组织的活动");
        }
        int created = 0;
        for (Long userId : registrationMapper.selectApprovedUserIds(activityId)) {
            Notification notification = create(
                    userId,
                    Constants.NotificationType.REMINDER_MANUAL,
                    "活动提醒",
                    "《" + activity.getTitle() + "》将于 " + activity.getStartTime().format(TIME_FORMATTER)
                            + " 在 " + activity.getLocation() + " 开始，请准时参加。",
                    activityId,
                    activityId,
                    "manual:" + activityId + ":" + userId
            );
            if (notification != null) {
                created++;
            }
        }
        return created;
    }

    /**
     * 活动开始前 24 小时内生成一次自动提醒，和手动提醒使用不同的去重键。
     */
    public int sendAutoReminders() {
        LocalDateTime now = LocalDateTime.now();
        List<Activity> activities = activityMapper.selectList(new LambdaQueryWrapper<Activity>()
                .eq(Activity::getStatus, Constants.ActivityStatus.REGISTRATION)
                .gt(Activity::getStartTime, now)
                .le(Activity::getStartTime, now.plusHours(24)));
        int created = 0;
        for (Activity activity : activities) {
            for (Long userId : registrationMapper.selectApprovedUserIds(activity.getId())) {
                Notification notification = create(
                        userId,
                        Constants.NotificationType.REMINDER_AUTO,
                        "活动即将开始",
                        "《" + activity.getTitle() + "》将在 24 小时内开始，时间："
                                + activity.getStartTime().format(TIME_FORMATTER)
                                + "，地点：" + activity.getLocation() + "。",
                        activity.getId(),
                        activity.getId(),
                        "auto:" + activity.getId() + ":" + userId
                );
                if (notification != null) {
                    created++;
                }
            }
        }
        return created;
    }
}
