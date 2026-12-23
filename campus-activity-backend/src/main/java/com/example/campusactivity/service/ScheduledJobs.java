package com.example.campusactivity.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class ScheduledJobs {

    private final ActivityService activityService;
    private final NotificationService notificationService;

    @Scheduled(fixedDelay = 60_000L, initialDelay = 15_000L)
    public void refreshActivityStatuses() {
        try {
            activityService.refreshStatuses();
        } catch (Exception ex) {
            log.warn("刷新活动状态失败: {}", ex.getMessage());
        }
    }

    @Scheduled(fixedDelay = 300_000L, initialDelay = 45_000L)
    public void sendAutomaticReminders() {
        try {
            int created = notificationService.sendAutoReminders();
            if (created > 0) {
                log.info("自动发送活动开始前提醒 {} 条", created);
            }
        } catch (Exception ex) {
            log.warn("自动提醒任务失败: {}", ex.getMessage());
        }
    }
}
