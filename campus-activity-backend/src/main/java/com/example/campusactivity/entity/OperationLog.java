package com.example.campusactivity.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("operation_log")
public class OperationLog {

    @TableId(type = IdType.AUTO)
    private Long id;
    private Long operatorId;
    private String operatorName;
    private String role;
    private String requestMethod;
    private String module;
    private String action;
    private String requestUri;
    private String ip;
    private String result;
    private String errorMessage;
    private Long durationMs;
    private LocalDateTime createdAt;
}
