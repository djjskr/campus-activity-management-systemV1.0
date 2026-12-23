package com.example.campusactivity.vo;

import java.time.LocalDateTime;

public record CheckinCodeVO(
        String code,
        String qrDataUrl,
        LocalDateTime windowStart,
        LocalDateTime windowEnd,
        LocalDateTime expiresAt,
        boolean valid,
        String activityStatus
) {
}
