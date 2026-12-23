package com.example.campusactivity.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ActivityCancelRequest(
        @NotBlank(message = "取消原因不能为空")
        @Size(max = 255, message = "取消原因不能超过255个字符")
        String reason
) {
}
