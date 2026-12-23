package com.example.campusactivity.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CategoryRequest(
        @NotBlank(message = "分类名称不能为空")
        @Size(min = 2, max = 50, message = "分类名称长度需为2-50个字符")
        String name,

        @Size(max = 255, message = "分类说明不能超过255个字符") String description,

        @Min(value = 0, message = "排序值不能为负数") Integer sortOrder,

        Boolean enabled
) {
}
