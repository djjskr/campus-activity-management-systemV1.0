package com.example.campusactivity.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("activity_checkin")
public class ActivityCheckin {

    @TableId(type = IdType.AUTO)
    private Long id;
    private Long activityId;
    private Long registrationId;
    private Long userId;
    private String status;
    private String method;
    private Long operatorId;
    private LocalDateTime checkinTime;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
