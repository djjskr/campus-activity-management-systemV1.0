package com.example.campusactivity.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;

public record ActivitySaveRequest(
        @NotBlank(message = "活动标题不能为空")
        @Size(min = 2, max = 50, message = "活动标题长度需为2-50个字符")
        String title,

        @NotNull(message = "活动分类不能为空") Long categoryId,

        @NotBlank(message = "活动详情不能为空")
        @Size(max = 5000, message = "活动详情不能超过5000个字符")
        String description,

        @NotBlank(message = "活动地点不能为空")
        @Size(max = 100, message = "活动地点不能超过100个字符")
        String location,

        @Size(max = 500, message = "封面地址不能超过500个字符") String coverUrl,

        @NotNull(message = "开始时间不能为空") LocalDateTime startTime,

        @NotNull(message = "结束时间不能为空") LocalDateTime endTime,

        @NotNull(message = "报名限额不能为空")
        @Min(value = 1, message = "报名限额至少为1")
        @Max(value = 5000, message = "报名限额不能超过5000")
        Integer capacity
) {
}
