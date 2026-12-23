package com.example.campusactivity.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record ChangePasswordRequest(
        @NotBlank(message = "原密码不能为空") String oldPassword,

        @NotBlank(message = "新密码不能为空")
        @Pattern(regexp = "^(?=.*[A-Za-z])(?=.*\\d).{6,20}$", message = "新密码长度6-20位，必须同时包含字母和数字")
        String newPassword,

        @NotBlank(message = "确认新密码不能为空") String confirmPassword
) {
}
