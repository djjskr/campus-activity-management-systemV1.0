package com.example.campusactivity.vo;

public record CheckinStatsVO(
        long expected,
        long checkedIn,
        long absent,
        long notCheckedIn,
        double checkinRate
) {
}
