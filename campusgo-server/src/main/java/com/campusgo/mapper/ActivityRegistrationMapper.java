package com.campusgo.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.campusgo.entity.ActivityRegistration;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

import java.time.LocalDateTime;

@Mapper
public interface ActivityRegistrationMapper extends BaseMapper<ActivityRegistration> {

    @Update("""
            UPDATE activity_registration
            SET status = #{cancelledStatus},
                cancel_reason = #{cancelReason},
                cancel_time = #{cancelTime}
            WHERE id = #{registrationId}
              AND user_id = #{userId}
              AND status = #{registeredStatus}
            """)
    int cancelRegistered(
            @Param("registrationId") Long registrationId,
            @Param("userId") Long userId,
            @Param("cancelReason") String cancelReason,
            @Param("cancelTime") LocalDateTime cancelTime,
            @Param("registeredStatus") Integer registeredStatus,
            @Param("cancelledStatus") Integer cancelledStatus
    );
}
