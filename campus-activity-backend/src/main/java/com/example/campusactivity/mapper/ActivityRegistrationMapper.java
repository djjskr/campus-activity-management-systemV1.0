package com.example.campusactivity.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.campusactivity.entity.ActivityRegistration;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface ActivityRegistrationMapper extends BaseMapper<ActivityRegistration> {

    @Select("SELECT * FROM activity_registration WHERE activity_id = #{activityId} AND user_id = #{userId}")
    ActivityRegistration selectByActivityAndUser(@Param("activityId") Long activityId,
                                                 @Param("userId") Long userId);

    @Select("SELECT COUNT(*) FROM activity_registration WHERE activity_id = #{activityId} AND status IN ('PENDING', 'APPROVED')")
    long countOccupied(@Param("activityId") Long activityId);

    @Select("SELECT COUNT(*) FROM activity_registration WHERE activity_id = #{activityId} AND status = #{status}")
    long countByActivityAndStatus(@Param("activityId") Long activityId,
                                  @Param("status") String status);

    @Select("SELECT user_id FROM activity_registration WHERE activity_id = #{activityId} AND status = 'APPROVED'")
    List<Long> selectApprovedUserIds(@Param("activityId") Long activityId);
}
