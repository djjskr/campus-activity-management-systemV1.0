package com.example.campusactivity.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ProfileUpdateRequest(
        @NotBlank(message = "真实姓名不能为空")
        @Size(max = 50, message = "真实姓名不能超过50个字符")
        String realName,

        @Size(max = 100, message = "学院/社团不能超过100个字符") String collegeClub,

        @NotBlank(message = "联系方式不能为空")
        @Size(max = 50, message = "联系方式不能超过50个字符")
        String contact
) {
}
