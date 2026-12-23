package com.example.campusactivity.mapper;

import com.example.campusactivity.dto.StatisticsQuery;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Map;

@Mapper
public interface StatisticsMapper {

    Map<String, Object> selectOverview(@Param("q") StatisticsQuery query);

    List<Map<String, Object>> selectMonthly(@Param("q") StatisticsQuery query);

    List<Map<String, Object>> selectCategoryStats(@Param("q") StatisticsQuery query);

    List<Map<String, Object>> selectHot(@Param("q") StatisticsQuery query);

    List<Map<String, Object>> selectStatusStats(@Param("q") StatisticsQuery query);
}
