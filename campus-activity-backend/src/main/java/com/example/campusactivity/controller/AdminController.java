package com.example.campusactivity.controller;

import com.example.campusactivity.common.PageResult;
import com.example.campusactivity.common.Result;
import com.example.campusactivity.dto.ApplicationReviewRequest;
import com.example.campusactivity.dto.CategoryRequest;
import com.example.campusactivity.dto.UserStatusRequest;
import com.example.campusactivity.entity.ActivityCategory;
import com.example.campusactivity.entity.OperationLog;
import com.example.campusactivity.service.AdminService;
import com.example.campusactivity.vo.OrganizerApplicationVO;
import com.example.campusactivity.vo.UserVO;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;

@Tag(name = "后台管理")
@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class AdminController {

    private final AdminService adminService;

    @GetMapping("/organizer-applications")
    public Result<PageResult<OrganizerApplicationVO>> applications(
            @RequestParam(required = false) String status,
            @RequestParam(defaultValue = "1") long page,
            @RequestParam(defaultValue = "10") long size) {
        return Result.success(adminService.pageApplications(status, Math.max(1, page), Math.max(1, Math.min(size, 50))));
    }

    @PutMapping("/organizer-applications/{id}/review")
    public Result<OrganizerApplicationVO> reviewApplication(@PathVariable Long id,
                                                            @Valid @RequestBody ApplicationReviewRequest request) {
        return Result.success(adminService.reviewApplication(id, request));
    }

    @GetMapping("/categories")
    public Result<List<ActivityCategory>> categories() {
        return Result.success(adminService.listCategories(false));
    }

    @PostMapping("/categories")
    public Result<ActivityCategory> createCategory(@Valid @RequestBody CategoryRequest request) {
        return Result.success("分类已新增", adminService.createCategory(request));
    }

    @PutMapping("/categories/{id}")
    public Result<ActivityCategory> updateCategory(@PathVariable Long id,
                                                   @Valid @RequestBody CategoryRequest request) {
        return Result.success("分类已更新", adminService.updateCategory(id, request));
    }

    @DeleteMapping("/categories/{id}")
    public Result<Void> deleteCategory(@PathVariable Long id) {
        adminService.deleteCategory(id);
        return Result.successMessage("分类已删除", null);
    }

    @GetMapping("/users")
    public Result<PageResult<UserVO>> users(@RequestParam(required = false) String keyword,
                                            @RequestParam(required = false) String role,
                                            @RequestParam(required = false) String status,
                                            @RequestParam(defaultValue = "1") long page,
                                            @RequestParam(defaultValue = "10") long size) {
        return Result.success(adminService.pageUsers(keyword, role, status,
                Math.max(1, page), Math.max(1, Math.min(size, 50))));
    }

    @PutMapping("/users/{id}/status")
    public Result<UserVO> updateUserStatus(@PathVariable Long id, @Valid @RequestBody UserStatusRequest request) {
        return Result.success(adminService.updateUserStatus(id, request.accountStatus()));
    }

    @GetMapping("/logs")
    public Result<PageResult<OperationLog>> logs(@RequestParam(required = false) String module,
                                                 @RequestParam(required = false) String keyword,
                                                 @RequestParam(required = false) LocalDate startDate,
                                                 @RequestParam(required = false) LocalDate endDate,
                                                 @RequestParam(defaultValue = "1") long page,
                                                 @RequestParam(defaultValue = "20") long size) {
        return Result.success(adminService.pageLogs(module, keyword, startDate, endDate,
                Math.max(1, page), Math.max(1, Math.min(size, 100))));
    }
}
