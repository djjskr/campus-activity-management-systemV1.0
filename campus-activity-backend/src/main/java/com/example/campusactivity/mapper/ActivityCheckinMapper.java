package com.example.campusactivity.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.campusactivity.entity.ActivityCheckin;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface ActivityCheckinMapper extends BaseMapper<ActivityCheckin> {

    @Select("SELECT * FROM activity_checkin WHERE registration_id = #{registrationId}")
    ActivityCheckin selectByRegistrationId(@Param("registrationId") Long registrationId);

    @Select("SELECT COUNT(*) FROM activity_checkin WHERE activity_id = #{activityId} AND status = #{status}")
    long countByActivityAndStatus(@Param("activityId") Long activityId,
                                  @Param("status") String status);

    @Select("SELECT COUNT(*) FROM activity_checkin WHERE user_id = #{userId} AND status = 'CHECKED_IN'")
    long countCheckedInByUser(@Param("userId") Long userId);
}
