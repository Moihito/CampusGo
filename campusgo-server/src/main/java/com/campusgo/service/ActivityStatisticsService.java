package com.campusgo.service;

import com.campusgo.security.AuthenticatedUser;
import com.campusgo.vo.ActivityStatisticsVO;

public interface ActivityStatisticsService {

    ActivityStatisticsVO getActivityStatistics(Long activityId, AuthenticatedUser currentUser);
}
