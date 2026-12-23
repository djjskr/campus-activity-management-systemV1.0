package com.example.campusactivity.dto;

import lombok.Data;

import java.time.LocalDate;

/**
 * 统计查询条件，范围由登录角色在服务层约束。
 */
@Data
public class StatisticsQuery {
    private Long organizerId;
    private Long categoryId;
    private LocalDate startDate;
    private LocalDate endDate;
}
