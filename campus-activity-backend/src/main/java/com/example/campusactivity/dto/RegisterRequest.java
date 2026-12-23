package com.example.campusactivity.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record RegisterRequest(
        @NotBlank(message = "用户名不能为空")
        @Pattern(regexp = "^[A-Za-z0-9_]{4,20}$", message = "用户名需为4-20位字母、数字或下划线")
        String username,

        @NotBlank(message = "密码不能为空")
        @Pattern(regexp = "^(?=.*[A-Za-z])(?=.*\\d).{6,20}$", message = "密码长度6-20位，必须同时包含字母和数字")
        String password,

        @NotBlank(message = "确认密码不能为空") String confirmPassword,

        @NotBlank(message = "真实姓名不能为空")
        @Size(max = 50, message = "真实姓名不能超过50个字符")
        String realName,

        @NotBlank(message = "学号不能为空")
        @Size(max = 30, message = "学号不能超过30个字符")
        String studentId,

        @Size(max = 100, message = "学院/社团不能超过100个字符") String collegeClub,

        @NotBlank(message = "联系方式不能为空")
        @Size(max = 50, message = "联系方式不能超过50个字符")
        String contact
) {
}
