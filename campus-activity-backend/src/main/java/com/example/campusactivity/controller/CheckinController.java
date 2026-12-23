package com.example.campusactivity.controller;

import com.example.campusactivity.common.PageResult;
import com.example.campusactivity.common.Result;
import com.example.campusactivity.dto.CheckinRequest;
import com.example.campusactivity.dto.ManualCheckinRequest;
import com.example.campusactivity.service.CheckinService;
import com.example.campusactivity.vo.CheckinCodeVO;
import com.example.campusactivity.vo.CheckinStatsVO;
import com.example.campusactivity.vo.CheckinVO;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "签到管理")
@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class CheckinController {

    private final CheckinService checkinService;

    @GetMapping("/activities/{activityId}/checkin-code")
    @PreAuthorize("hasAnyRole('ORGANIZER', 'ADMIN')")
    public Result<CheckinCodeVO> getCode(@PathVariable Long activityId) {
        return Result.success(checkinService.getCode(activityId));
    }

    @PostMapping("/activities/{activityId}/checkin-code")
    @PreAuthorize("hasAnyRole('ORGANIZER', 'ADMIN')")
    public Result<CheckinCodeVO> generateCode(@PathVariable Long activityId) {
        return Result.success("签到码已生成，旧签到码已失效", checkinService.generateCode(activityId));
    }

    @PostMapping("/activities/{activityId}/checkin")
    @PreAuthorize("hasAnyRole('STUDENT', 'ORGANIZER')")
    public Result<CheckinVO> checkin(@PathVariable Long activityId, @Valid @RequestBody CheckinRequest request) {
        return Result.success("签到成功", checkinService.studentCheckin(activityId, request));
    }

    @PostMapping("/activities/{activityId}/checkin/manual")
    @PreAuthorize("hasAnyRole('ORGANIZER', 'ADMIN')")
    public Result<CheckinVO> manual(@PathVariable Long activityId,
                                    @Valid @RequestBody ManualCheckinRequest request) {
        return Result.success("签到状态已更新", checkinService.manualCheckin(activityId, request));
    }

    @GetMapping("/activities/{activityId}/checkins")
    @PreAuthorize("hasAnyRole('ORGANIZER', 'ADMIN')")
    public Result<PageResult<CheckinVO>> page(@PathVariable Long activityId,
                                              @RequestParam(required = false) String checkinStatus,
                                              @RequestParam(required = false) String keyword,
                                              @RequestParam(defaultValue = "1") long page,
                                              @RequestParam(defaultValue = "20") long size) {
        return Result.success(checkinService.page(activityId, checkinStatus, keyword,
                Math.max(1, page), Math.max(1, Math.min(size, 100))));
    }

    @GetMapping("/activities/{activityId}/checkin-stats")
    @PreAuthorize("hasAnyRole('ORGANIZER', 'ADMIN')")
    public Result<CheckinStatsVO> stats(@PathVariable Long activityId) {
        return Result.success(checkinService.stats(activityId));
    }
}
