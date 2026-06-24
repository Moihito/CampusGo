package com.campusgo.vo;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class AdminDashboardVO {

    private Long totalUsers;

    private Long totalActivities;

    private Long pendingReviewActivities;

    private Long publishedActivities;

    private Long totalRegistrations;

    private Long totalCheckIns;

    private Long draftCount;

    private Long pendingReviewCount;

    private Long publishedCount;

    private Long rejectedCount;

    private Long finishedCount;

    private Long cancelledCount;

    private List<DashboardRecentActivityVO> recentActivities;
}
