package com.example.campusactivity.vo;

import com.example.campusactivity.entity.User;

import java.time.LocalDateTime;

public record UserVO(
        Long id,
        String username,
        String realName,
        String studentId,
        String collegeClub,
        String contact,
        String avatarUrl,
        String role,
        String accountStatus,
        LocalDateTime createdAt
) {
    public static UserVO from(User user) {
        if (user == null) {
            return null;
        }
        return new UserVO(
                user.getId(),
                user.getUsername(),
                user.getRealName(),
                user.getStudentId(),
                user.getCollegeClub(),
                user.getContact(),
                user.getAvatarUrl(),
                user.getRole(),
                user.getAccountStatus(),
                user.getCreatedAt()
        );
    }
}
