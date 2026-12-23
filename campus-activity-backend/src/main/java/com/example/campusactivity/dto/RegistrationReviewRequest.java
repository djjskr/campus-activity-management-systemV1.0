package com.example.campusactivity.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record RegistrationReviewRequest(
        @NotBlank(message = "审核结果不能为空")
        @Pattern(regexp = "APPROVED|REJECTED", message = "审核结果只能为 APPROVED 或 REJECTED")
        String status,

        @Size(max = 255, message = "拒绝原因不能超过255个字符") String rejectReason
) {
}
