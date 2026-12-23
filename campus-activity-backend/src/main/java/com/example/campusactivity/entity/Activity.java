package com.example.campusactivity.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("activity")
public class Activity {

    @TableId(type = IdType.AUTO)
    private Long id;
    private String title;
    private Long categoryId;
    private Long organizerId;
    private String description;
    private String location;
    private String coverUrl;
    private LocalDateTime startTime;
    private LocalDateTime endTime;
    private Integer capacity;
    private String status;
    private String cancelReason;
    private String checkinCode;
    private LocalDateTime checkinCodeExpiresAt;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
