package com.example.campusactivity.vo;

import java.time.LocalDateTime;

public record CheckinVO(
        Long registrationId,
        Long userId,
        String signName,
        String studentId,
        String contact,
        String registrationStatus,
        String checkinStatus,
        String method,
        LocalDateTime checkinTime,
        Long operatorId,
        String operatorName
) {
}
