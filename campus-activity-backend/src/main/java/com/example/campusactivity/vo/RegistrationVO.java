package com.example.campusactivity.vo;

import java.time.LocalDateTime;

public record RegistrationVO(
        Long id,
        Long activityId,
        String activityTitle,
        LocalDateTime startTime,
        LocalDateTime endTime,
        String location,
        String activityStatus,
        Long userId,
        String signName,
        String studentId,
        String contact,
        String remark,
        String status,
        String rejectReason,
        String checkinStatus,
        LocalDateTime checkinTime,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {
}
