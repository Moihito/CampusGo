package com.campusgo.mapper;

import com.campusgo.vo.ActivityStatisticsVO;
import com.campusgo.vo.RecentCheckInVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface ActivityStatisticsMapper {

    @Select("""
            SELECT
                SUM(CASE WHEN status = 1 THEN 1 ELSE 0 END) AS registered_count,
                SUM(CASE WHEN status = 0 THEN 1 ELSE 0 END) AS cancelled_count,
                SUM(CASE WHEN status = 2 THEN 1 ELSE 0 END) AS waitlisted_count,
                SUM(CASE WHEN status = 3 THEN 1 ELSE 0 END) AS invalid_count
            FROM activity_registration
            WHERE activity_id = #{activityId}
            """)
    ActivityStatisticsVO selectRegistrationStatusStats(@Param("activityId") Long activityId);

    @Select("""
            SELECT
                SUM(CASE WHEN check_in_type = 1 THEN 1 ELSE 0 END) AS scan_check_in_count,
                SUM(CASE WHEN check_in_type = 2 THEN 1 ELSE 0 END) AS manual_check_in_count
            FROM check_in_record
            WHERE activity_id = #{activityId}
            """)
    ActivityStatisticsVO selectCheckInTypeStats(@Param("activityId") Long activityId);

    @Select("""
            SELECT
                u.real_name AS attendee_name,
                u.student_no AS student_no,
                ar.registration_no AS registration_no,
                cir.check_in_type AS check_in_type,
                CASE cir.check_in_type
                    WHEN 1 THEN '扫码签到'
                    WHEN 2 THEN '手动签到'
                    ELSE '未知'
                END AS check_in_type_text,
                cir.check_in_time AS check_in_time
            FROM check_in_record cir
            INNER JOIN activity_registration ar ON ar.id = cir.registration_id
            INNER JOIN sys_user u ON u.id = cir.user_id
            WHERE cir.activity_id = #{activityId}
            ORDER BY cir.check_in_time DESC, cir.id DESC
            LIMIT 5
            """)
    List<RecentCheckInVO> selectRecentCheckIns(@Param("activityId") Long activityId);
}
