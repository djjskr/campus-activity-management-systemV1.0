package com.example.campusactivity.controller;

import com.example.campusactivity.common.PageResult;
import com.example.campusactivity.common.Result;
import com.example.campusactivity.dto.RegistrationRequest;
import com.example.campusactivity.dto.RegistrationReviewRequest;
import com.example.campusactivity.service.RegistrationService;
import com.example.campusactivity.vo.RegistrationResultVO;
import com.example.campusactivity.vo.RegistrationStatsVO;
import com.example.campusactivity.vo.RegistrationVO;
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

@Tag(name = "报名管理")
@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class RegistrationController {

    private final RegistrationService registrationService;

    @PostMapping("/activities/{activityId}/registrations")
    @PreAuthorize("hasAnyRole('STUDENT', 'ORGANIZER')")
    public Result<RegistrationResultVO> register(@PathVariable Long activityId,
                                                 @Valid @RequestBody RegistrationRequest request) {
        return Result.success(registrationService.register(activityId, request));
    }

    @DeleteMapping("/registrations/{registrationId}")
    @PreAuthorize("hasAnyRole('STUDENT', 'ORGANIZER')")
    public Result<Void> cancel(@PathVariable Long registrationId) {
        registrationService.cancel(registrationId);
        return Result.successMessage("报名已取消", null);
    }

    @PutMapping("/registrations/{registrationId}/review")
    @PreAuthorize("hasAnyRole('ORGANIZER', 'ADMIN')")
    public Result<RegistrationVO> review(@PathVariable Long registrationId,
                                         @Valid @RequestBody RegistrationReviewRequest request) {
        return Result.success(registrationService.review(registrationId, request));
    }

    @GetMapping("/activities/{activityId}/registrations")
    @PreAuthorize("hasAnyRole('ORGANIZER', 'ADMIN')")
    public Result<PageResult<RegistrationVO>> page(@PathVariable Long activityId,
                                                   @RequestParam(required = false) String status,
                                                   @RequestParam(required = false) String keyword,
                                                   @RequestParam(defaultValue = "1") long page,
                                                   @RequestParam(defaultValue = "20") long size) {
        return Result.success(registrationService.pageByActivity(activityId, status, keyword,
                Math.max(1, page), Math.max(1, Math.min(size, 100))));
    }

    @GetMapping("/activities/{activityId}/registration-stats")
    @PreAuthorize("hasAnyRole('ORGANIZER', 'ADMIN')")
    public Result<RegistrationStatsVO> stats(@PathVariable Long activityId) {
        return Result.success(registrationService.stats(activityId));
    }
}
