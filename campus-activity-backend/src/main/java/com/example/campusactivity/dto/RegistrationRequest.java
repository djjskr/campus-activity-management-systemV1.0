package com.example.campusactivity.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RegistrationRequest(
        @NotBlank(message = "联系方式不能为空")
        @Size(max = 50, message = "联系方式不能超过50个字符")
        String contact,

        @Size(max = 255, message = "备注不能超过255个字符") String remark
) {
}
