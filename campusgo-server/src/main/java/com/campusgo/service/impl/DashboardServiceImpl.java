package com.campusgo.service.impl;

import com.campusgo.common.ResultCode;
import com.campusgo.exception.BusinessException;
import com.campusgo.mapper.DashboardMapper;
import com.campusgo.security.AuthenticatedUser;
import com.campusgo.service.DashboardService;
import com.campusgo.vo.AdminDashboardVO;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class DashboardServiceImpl implements DashboardService {

    private static final String ROLE_ADMIN = "ADMIN";

    private final DashboardMapper dashboardMapper;

    public DashboardServiceImpl(DashboardMapper dashboardMapper) {
        this.dashboardMapper = dashboardMapper;
    }

    @Override
    public AdminDashboardVO getAdminOverview(AuthenticatedUser currentUser) {
        if (currentUser.getRoles() == null || !currentUser.getRoles().contains(ROLE_ADMIN)) {
            throw new BusinessException(ResultCode.FORBIDDEN);
        }

        AdminDashboardVO overview = dashboardMapper.selectOverview();
        AdminDashboardVO distribution = dashboardMapper.selectActivityStatusDistribution();
        AdminDashboardVO vo = new AdminDashboardVO();
        vo.setTotalUsers(zeroIfNull(overview.getTotalUsers()));
        vo.setTotalActivities(zeroIfNull(overview.getTotalActivities()));
        vo.setPendingReviewActivities(zeroIfNull(overview.getPendingReviewActivities()));
        vo.setPublishedActivities(zeroIfNull(overview.getPublishedActivities()));
        vo.setTotalRegistrations(zeroIfNull(overview.getTotalRegistrations()));
        vo.setTotalCheckIns(zeroIfNull(overview.getTotalCheckIns()));
        vo.setDraftCount(zeroIfNull(distribution == null ? null : distribution.getDraftCount()));
        vo.setPendingReviewCount(zeroIfNull(distribution == null ? null : distribution.getPendingReviewCount()));
        vo.setPublishedCount(zeroIfNull(distribution == null ? null : distribution.getPublishedCount()));
        vo.setRejectedCount(zeroIfNull(distribution == null ? null : distribution.getRejectedCount()));
        vo.setFinishedCount(zeroIfNull(distribution == null ? null : distribution.getFinishedCount()));
        vo.setCancelledCount(zeroIfNull(distribution == null ? null : distribution.getCancelledCount()));
        vo.setRecentActivities(dashboardMapper.selectRecentActivities());
        if (vo.getRecentActivities() == null) {
            vo.setRecentActivities(List.of());
        }
        return vo;
    }

    private Long zeroIfNull(Long value) {
        return value == null ? 0L : value;
    }
}
