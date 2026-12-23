package com.example.campusactivity.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.campusactivity.entity.Activity;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

@Mapper
public interface ActivityMapper extends BaseMapper<Activity> {

    @Update("UPDATE activity SET status = 'ENDED' WHERE status IN ('REGISTRATION', 'ONGOING') AND end_time <= NOW()")
    int refreshEnded();

    @Update("UPDATE activity SET status = 'ONGOING' WHERE status = 'REGISTRATION' AND start_time <= NOW() AND end_time > NOW()")
    int refreshOngoing();

    @Select("SELECT * FROM activity WHERE id = #{id} FOR UPDATE")
    Activity selectByIdForUpdate(@Param("id") Long id);

    @Update("UPDATE activity SET checkin_code = NULL, checkin_code_expires_at = NULL WHERE id = #{id}")
    int clearCheckinCode(@Param("id") Long id);
}
