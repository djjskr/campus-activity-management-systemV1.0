package com.example.campusactivity.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CheckinRequest(
        @NotBlank(message = "签到码不能为空")
        @Size(max = 64, message = "签到码格式不正确")
        String code
) {
}
