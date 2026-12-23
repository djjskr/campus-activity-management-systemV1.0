package com.example.campusactivity.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

public record ManualCheckinRequest(
        @NotNull(message = "报名记录不能为空") Long registrationId,

        @NotBlank(message = "签到状态不能为空")
        @Pattern(regexp = "CHECKED_IN|ABSENT", message = "签到状态只能为 CHECKED_IN 或 ABSENT")
        String status
) {
}
