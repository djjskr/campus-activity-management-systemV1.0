package com.example.campusactivity.vo;

import java.time.LocalDateTime;

public record ActivityVO(
        Long id,
        String title,
        Long categoryId,
        String categoryName,
        Long organizerId,
        String organizerName,
        String description,
        String location,
        String coverUrl,
        LocalDateTime startTime,
        LocalDateTime endTime,
        Integer capacity,
        String status,
        String cancelReason,
        long approvedCount,
        long pendingCount,
        long occupiedCount,
        long remaining,
        boolean favorite,
        String myRegistrationStatus,
        Long myRegistrationId,
        String myCheckinStatus,
        boolean canManage,
        LocalDateTime createdAt
) {
}
