package com.example.campusactivity.vo;

public record ProfileOverviewVO(
        long registrationCount,
        long checkinCount,
        long favoriteCount,
        long unreadCount,
        long publishedActivityCount
) {
}
