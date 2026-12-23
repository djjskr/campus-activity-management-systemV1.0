package com.example.campusactivity.controller;

import com.example.campusactivity.common.PageResult;
import com.example.campusactivity.common.Result;
import com.example.campusactivity.dto.AnnouncementRequest;
import com.example.campusactivity.entity.Announcement;
import com.example.campusactivity.entity.Notification;
import com.example.campusactivity.security.SecurityUtils;
import com.example.campusactivity.service.AnnouncementService;
import com.example.campusactivity.service.NotificationService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Tag(name = "通知与公告")
@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class NotificationController {

    private final NotificationService notificationService;
    private final AnnouncementService announcementService;

    @GetMapping("/notifications")
    public Result<PageResult<Notification>> page(@RequestParam(required = false) Boolean readFlag,
                                                 @RequestParam(required = false) String type,
                                                 @RequestParam(defaultValue = "1") long page,
                                                 @RequestParam(defaultValue = "10") long size) {
        return Result.success(notificationService.pageMy(SecurityUtils.requireUser().id(), readFlag, type,
                Math.max(1, page), Math.max(1, Math.min(size, 50))));
    }

    @GetMapping("/notifications/unread-count")
    public Result<Long> unreadCount() {
        return Result.success(notificationService.unreadCount(SecurityUtils.requireUser().id()));
    }

    @PutMapping("/notifications/{id}/read")
    public Result<Void> read(@PathVariable Long id) {
        notificationService.markRead(SecurityUtils.requireUser().id(), id);
        return Result.success();
    }

    @PutMapping("/notifications/read-all")
    public Result<Void> readAll() {
        notificationService.markAllRead(SecurityUtils.requireUser().id());
        return Result.success();
    }

    @PostMapping("/activities/{activityId}/reminders")
    @PreAuthorize("hasAnyRole('ORGANIZER', 'ADMIN')")
    public Result<Integer> remind(@PathVariable Long activityId) {
        return Result.success(notificationService.sendManualReminder(activityId));
    }

    @GetMapping("/announcements")
    public Result<List<Announcement>> announcements() {
        return Result.success(announcementService.listPublic());
    }

    @GetMapping("/admin/announcements")
    @PreAuthorize("hasRole('ADMIN')")
    public Result<List<Announcement>> adminAnnouncements() {
        return Result.success(announcementService.listAll());
    }

    @PostMapping("/admin/announcements")
    @PreAuthorize("hasRole('ADMIN')")
    public Result<Announcement> createAnnouncement(@Valid @RequestBody AnnouncementRequest request) {
        return Result.success("公告已发布", announcementService.create(request));
    }

    @PutMapping("/admin/announcements/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public Result<Announcement> updateAnnouncement(@PathVariable Long id,
                                                  @Valid @RequestBody AnnouncementRequest request) {
        return Result.success("公告已更新", announcementService.update(id, request));
    }
}
