package com.example.campusactivity.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record OrganizerApplicationRequest(
        @NotBlank(message = "所属学院/社团不能为空")
        @Size(max = 100, message = "所属学院/社团不能超过100个字符")
        String collegeClub,

        @NotBlank(message = "联系方式不能为空")
        @Size(max = 50, message = "联系方式不能超过50个字符")
        String contact,

        @NotBlank(message = "申请理由不能为空")
        @Size(max = 500, message = "申请理由不能超过500个字符")
        String reason
) {
}
