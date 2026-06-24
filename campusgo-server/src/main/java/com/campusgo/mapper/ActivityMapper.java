package com.campusgo.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.campusgo.entity.Activity;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

@Mapper
public interface ActivityMapper extends BaseMapper<Activity> {

    @Update("""
            UPDATE activity
            SET registration_count = registration_count + 1
            WHERE id = #{activityId}
              AND status = 2
              AND (max_participants = 0 OR registration_count < max_participants)
            """)
    int occupyRegistrationQuota(@Param("activityId") Long activityId);

    @Update("""
            UPDATE activity
            SET registration_count = CASE
                WHEN registration_count > 0 THEN registration_count - 1
                ELSE 0
            END
            WHERE id = #{activityId}
            """)
    int releaseRegistrationQuota(@Param("activityId") Long activityId);

    @Update("""
            UPDATE activity
            SET check_in_count = check_in_count + 1
            WHERE id = #{activityId}
            """)
    int increaseCheckInCount(@Param("activityId") Long activityId);
}
