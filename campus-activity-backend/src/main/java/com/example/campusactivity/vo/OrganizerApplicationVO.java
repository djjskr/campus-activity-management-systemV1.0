package com.example.campusactivity.vo;

import java.time.LocalDateTime;

public record OrganizerApplicationVO(
        Long id,
        Long userId,
        String username,
        String realName,
        String studentId,
        String collegeClub,
        String contact,
        String reason,
        String status,
        String rejectReason,
        Long reviewerId,
        String reviewerName,
        LocalDateTime reviewedAt,
        LocalDateTime createdAt
) {
}
