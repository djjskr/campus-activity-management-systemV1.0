package com.example.campusactivity.vo;

public record RegistrationStatsVO(
        Integer capacity,
        long pending,
        long approved,
        long rejected,
        long canceled,
        long occupied,
        long remaining,
        long checkedIn
) {
}
