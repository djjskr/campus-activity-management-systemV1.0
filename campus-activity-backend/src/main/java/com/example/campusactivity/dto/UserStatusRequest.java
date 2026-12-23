package com.example.campusactivity.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record UserStatusRequest(
        @NotBlank(message = "账号状态不能为空")
        @Pattern(regexp = "NORMAL|DISABLED", message = "账号状态只能为 NORMAL 或 DISABLED")
        String accountStatus
) {
}
