package com.example.campusactivity.controller;

import com.example.campusactivity.common.PageResult;
import com.example.campusactivity.common.Result;
import com.example.campusactivity.dto.ActivityCancelRequest;
import com.example.campusactivity.dto.ActivityQuery;
import com.example.campusactivity.dto.ActivitySaveRequest;
import com.example.campusactivity.entity.ActivityCategory;
import com.example.campusactivity.service.ActivityService;
import com.example.campusactivity.vo.ActivityVO;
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
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Map;

@Tag(name = "活动管理")
@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class ActivityController {

    private final ActivityService activityService;

    @GetMapping("/activities")
    public Result<PageResult<ActivityVO>> page(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Long categoryId,
            @RequestParam(required = false) String status,
            @RequestParam(defaultValue = "1") long page,
            @RequestParam(defaultValue = "12") long size,
            @RequestParam(required = false) Boolean mine) {
        ActivityQuery query = new ActivityQuery(keyword, categoryId, status, page, size);
        return Result.success(activityService.pageActivities(query, Boolean.TRUE.equals(mine)));
    }

    @GetMapping("/activities/{id}")
    public Result<ActivityVO> detail(@PathVariable Long id) {
        return Result.success(activityService.detail(id));
    }

    @PostMapping("/activities")
    @PreAuthorize("hasRole('ORGANIZER')")
    public Result<ActivityVO> create(@Valid @RequestBody ActivitySaveRequest request) {
        return Result.success("活动发布成功", activityService.create(request));
    }

    @PutMapping("/activities/{id}")
    @PreAuthorize("hasRole('ORGANIZER')")
    public Result<ActivityVO> update(@PathVariable Long id, @Valid @RequestBody ActivitySaveRequest request) {
        return Result.success("活动信息已更新", activityService.update(id, request));
    }

    @PostMapping("/activities/{id}/cancel")
    @PreAuthorize("hasAnyRole('ORGANIZER', 'ADMIN')")
    public Result<ActivityVO> cancel(@PathVariable Long id, @Valid @RequestBody ActivityCancelRequest request) {
        return Result.success("活动已取消", activityService.cancel(id, request));
    }

    @PostMapping("/activities/upload-cover")
    @PreAuthorize("hasRole('ORGANIZER')")
    public Result<Map<String, String>> uploadCover(@RequestParam("file") MultipartFile file) {
        return Result.success(Map.of("url", activityService.uploadCover(file)));
    }

    @GetMapping("/categories")
    public Result<List<ActivityCategory>> categories() {
        return Result.success(activityService.listEnabledCategories());
    }
}
