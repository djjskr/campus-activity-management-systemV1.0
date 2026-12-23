package com.example.campusactivity.vo;

public record DashboardStatVO(
        long totalActivities,
        long registeredCount,
        long checkedInCount,
        long absentCount,
        long pendingCount,
        double checkinRate
) {
}
