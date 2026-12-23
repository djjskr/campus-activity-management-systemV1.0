package com.example.campusactivity.controller;

import com.example.campusactivity.common.Result;
import com.example.campusactivity.service.StatisticsService;
import com.example.campusactivity.vo.DashboardStatVO;
import com.example.campusactivity.vo.ExportFile;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.Map;

@Tag(name = "统计与导出")
@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class StatisticsController {

    private final StatisticsService statisticsService;

    @GetMapping("/statistics/overview")
    @PreAuthorize("hasAnyRole('ORGANIZER', 'ADMIN')")
    public Result<DashboardStatVO> overview(@RequestParam(required = false) Long categoryId,
                                            @RequestParam(required = false) LocalDate startDate,
                                            @RequestParam(required = false) LocalDate endDate) {
        return Result.success(statisticsService.overview(categoryId, startDate, endDate));
    }

    @GetMapping("/statistics/charts")
    @PreAuthorize("hasAnyRole('ORGANIZER', 'ADMIN')")
    public Result<Map<String, Object>> charts(@RequestParam(required = false) Long categoryId,
                                              @RequestParam(required = false) LocalDate startDate,
                                              @RequestParam(required = false) LocalDate endDate) {
        return Result.success(statisticsService.charts(categoryId, startDate, endDate));
    }

    @GetMapping("/activities/{activityId}/registrations/export")
    @PreAuthorize("hasAnyRole('ORGANIZER', 'ADMIN')")
    public ResponseEntity<byte[]> exportRegistrations(@PathVariable Long activityId,
                                                      @RequestParam(required = false) String status,
                                                      @RequestParam(required = false) String keyword) {
        return asExcel(statisticsService.exportRegistrations(activityId, status, keyword));
    }

    @GetMapping("/activities/{activityId}/checkins/export")
    @PreAuthorize("hasAnyRole('ORGANIZER', 'ADMIN')")
    public ResponseEntity<byte[]> exportCheckins(@PathVariable Long activityId,
                                                 @RequestParam(required = false) String checkinStatus,
                                                 @RequestParam(required = false) String keyword) {
        return asExcel(statisticsService.exportCheckins(activityId, checkinStatus, keyword));
    }

    private ResponseEntity<byte[]> asExcel(ExportFile file) {
        String encoded = URLEncoder.encode(file.filename(), StandardCharsets.UTF_8).replace("+", "%20");
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(file.contentType()))
                .header("Content-Disposition", "attachment; filename*=UTF-8''" + encoded)
                .body(file.content());
    }
}
