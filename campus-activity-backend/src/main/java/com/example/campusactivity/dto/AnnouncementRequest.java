package com.example.campusactivity.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;

public record AnnouncementRequest(
        @NotBlank(message = "公告标题不能为空")
        @Size(min = 2, max = 50, message = "公告标题长度需为2-50个字符")
        String title,

        @NotBlank(message = "公告内容不能为空")
        @Size(max = 5000, message = "公告内容不能超过5000个字符")
        String content,

        @NotBlank(message = "公告类型不能为空")
        @Size(max = 30, message = "公告类型不能超过30个字符")
        String type,

        Boolean pinned,

        @NotBlank(message = "公告状态不能为空")
        @Pattern(regexp = "PUBLISHED|HIDDEN", message = "公告状态只能为 PUBLISHED 或 HIDDEN")
        String status,

        LocalDateTime validFrom,

        LocalDateTime validUntil
) {
}
