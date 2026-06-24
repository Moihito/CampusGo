package com.campusgo.mapper;

import com.campusgo.vo.AdminDashboardVO;
import com.campusgo.vo.DashboardRecentActivityVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface DashboardMapper {

    @Select("""
            SELECT
                (SELECT COUNT(*) FROM sys_user) AS total_users,
                (SELECT COUNT(*) FROM activity) AS total_activities,
                (SELECT COUNT(*) FROM activity WHERE status = 1) AS pending_review_activities,
                (SELECT COUNT(*) FROM activity WHERE status = 2) AS published_activities,
                (SELECT COUNT(*) FROM activity_registration) AS total_registrations,
                (SELECT COUNT(*) FROM check_in_record) AS total_check_ins
            """)
    AdminDashboardVO selectOverview();

    @Select("""
            SELECT
                SUM(CASE WHEN status = 0 THEN 1 ELSE 0 END) AS draft_count,
                SUM(CASE WHEN status = 1 THEN 1 ELSE 0 END) AS pending_review_count,
                SUM(CASE WHEN status = 2 THEN 1 ELSE 0 END) AS published_count,
                SUM(CASE WHEN status = 7 THEN 1 ELSE 0 END) AS rejected_count,
                SUM(CASE WHEN status = 5 THEN 1 ELSE 0 END) AS finished_count,
                SUM(CASE WHEN status = 6 THEN 1 ELSE 0 END) AS cancelled_count
            FROM activity
            """)
    AdminDashboardVO selectActivityStatusDistribution();

    @Select("""
            SELECT
                a.id AS id,
                a.title AS title,
                a.status AS status,
                CASE a.status
                    WHEN 0 THEN '草稿'
                    WHEN 1 THEN '待审核'
                    WHEN 2 THEN '已发布'
                    WHEN 3 THEN '报名截止'
                    WHEN 4 THEN '进行中'
                    WHEN 5 THEN '已结束'
                    WHEN 6 THEN '已取消'
                    WHEN 7 THEN '审核驳回'
                    ELSE '未知'
                END AS status_text,
                u.real_name AS creator_name,
                a.registration_count AS registration_count,
                a.check_in_count AS check_in_count,
                a.create_time AS create_time
            FROM activity a
            LEFT JOIN sys_user u ON u.id = a.organizer_id
            ORDER BY COALESCE(a.publish_time, a.create_time) DESC, a.id DESC
            LIMIT 5
            """)
    List<DashboardRecentActivityVO> selectRecentActivities();
}
