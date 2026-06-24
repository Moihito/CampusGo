package com.campusgo.controller;

import com.campusgo.common.ApiResponse;
import com.campusgo.security.AuthenticatedUser;
import com.campusgo.service.ActivityStatisticsService;
import com.campusgo.service.DashboardService;
import com.campusgo.vo.ActivityStatisticsVO;
import com.campusgo.vo.AdminDashboardVO;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
public class StatisticsController {

    private final ActivityStatisticsService activityStatisticsService;

    private final DashboardService dashboardService;

    public StatisticsController(
            ActivityStatisticsService activityStatisticsService,
            DashboardService dashboardService
    ) {
        this.activityStatisticsService = activityStatisticsService;
        this.dashboardService = dashboardService;
    }

    @GetMapping("/activities/{activityId}/statistics")
    public ApiResponse<ActivityStatisticsVO> getActivityStatistics(
            @PathVariable Long activityId,
            Authentication authentication
    ) {
        return ApiResponse.success(activityStatisticsService.getActivityStatistics(
                activityId,
                currentUser(authentication)
        ));
    }

    @GetMapping("/admin/dashboard/overview")
    public ApiResponse<AdminDashboardVO> getAdminOverview(Authentication authentication) {
        return ApiResponse.success(dashboardService.getAdminOverview(currentUser(authentication)));
    }

    private AuthenticatedUser currentUser(Authentication authentication) {
        return (AuthenticatedUser) authentication.getPrincipal();
    }
}
