package com.example.campusactivity.dto;

public record ActivityQuery(
        String keyword,
        Long categoryId,
        String status,
        long page,
        long size
) {
}
