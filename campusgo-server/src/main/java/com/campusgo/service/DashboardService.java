package com.campusgo.service;

import com.campusgo.security.AuthenticatedUser;
import com.campusgo.vo.AdminDashboardVO;

public interface DashboardService {

    AdminDashboardVO getAdminOverview(AuthenticatedUser currentUser);
}
