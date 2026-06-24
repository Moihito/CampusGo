package com.campusgo.service.impl;

import com.campusgo.common.ResultCode;
import com.campusgo.entity.Activity;
import com.campusgo.exception.BusinessException;
import com.campusgo.mapper.ActivityMapper;
import com.campusgo.mapper.ActivityStatisticsMapper;
import com.campusgo.security.AuthenticatedUser;
import com.campusgo.service.ActivityStatisticsService;
import com.campusgo.vo.ActivityStatisticsVO;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

@Service
public class ActivityStatisticsServiceImpl implements ActivityStatisticsService {

    private static final String ROLE_ORGANIZER = "ORGANIZER";

    private static final String ROLE_ADMIN = "ADMIN";

    private final ActivityMapper activityMapper;

    private final ActivityStatisticsMapper statisticsMapper;

    public ActivityStatisticsServiceImpl(
            ActivityMapper activityMapper,
            ActivityStatisticsMapper statisticsMapper
    ) {
        this.activityMapper = activityMapper;
        this.statisticsMapper = statisticsMapper;
    }

    @Override
    public ActivityStatisticsVO getActivityStatistics(Long activityId, AuthenticatedUser currentUser) {
        Activity activity = activityMapper.selectById(activityId);
        if (activity == null) {
            throw new BusinessException(ResultCode.NOT_FOUND);
        }
        requireOwnerOrAdmin(activity, currentUser);

        ActivityStatisticsVO registrationStats = statisticsMapper.selectRegistrationStatusStats(activityId);
        ActivityStatisticsVO checkInStats = statisticsMapper.selectCheckInTypeStats(activityId);

        Integer maxParticipants = zeroIfNull(activity.getMaxParticipants());
        Integer registrationCount = zeroIfNull(activity.getRegistrationCount());
        Integer checkInCount = zeroIfNull(activity.getCheckInCount());

        ActivityStatisticsVO vo = new ActivityStatisticsVO();
        vo.setActivityId(activity.getId());
        vo.setActivityTitle(activity.getTitle());
        vo.setActivityStatus(activity.getStatus());
        vo.setMaxParticipants(maxParticipants);
        vo.setRegistrationCount(registrationCount);
        vo.setCheckInCount(checkInCount);
        vo.setRemainingSlots(maxParticipants == 0 ? null : Math.max(maxParticipants - registrationCount, 0));
        vo.setRegistrationRate(maxParticipants == 0 ? null : percentage(registrationCount, maxParticipants));
        vo.setCheckInRate(registrationCount == 0 ? BigDecimal.ZERO : percentage(checkInCount, registrationCount));
        vo.setRegisteredCount(zeroIfNull(registrationStats == null ? null : registrationStats.getRegisteredCount()));
        vo.setCancelledCount(zeroIfNull(registrationStats == null ? null : registrationStats.getCancelledCount()));
        vo.setWaitlistedCount(zeroIfNull(registrationStats == null ? null : registrationStats.getWaitlistedCount()));
        vo.setInvalidCount(zeroIfNull(registrationStats == null ? null : registrationStats.getInvalidCount()));
        vo.setScanCheckInCount(zeroIfNull(checkInStats == null ? null : checkInStats.getScanCheckInCount()));
        vo.setManualCheckInCount(zeroIfNull(checkInStats == null ? null : checkInStats.getManualCheckInCount()));
        vo.setRecentCheckIns(statisticsMapper.selectRecentCheckIns(activityId));
        if (vo.getRecentCheckIns() == null) {
            vo.setRecentCheckIns(List.of());
        }
        return vo;
    }

    private void requireOwnerOrAdmin(Activity activity, AuthenticatedUser currentUser) {
        if (hasRole(currentUser, ROLE_ADMIN)) {
            return;
        }
        if (!hasRole(currentUser, ROLE_ORGANIZER) || !activity.getOrganizerId().equals(currentUser.getUserId())) {
            throw new BusinessException(ResultCode.FORBIDDEN);
        }
    }

    private boolean hasRole(AuthenticatedUser currentUser, String role) {
        return currentUser.getRoles() != null && currentUser.getRoles().contains(role);
    }

    private BigDecimal percentage(Integer numerator, Integer denominator) {
        return BigDecimal.valueOf(numerator)
                .multiply(BigDecimal.valueOf(100))
                .divide(BigDecimal.valueOf(denominator), 2, RoundingMode.HALF_UP);
    }

    private Integer zeroIfNull(Integer value) {
        return value == null ? 0 : value;
    }

    private Long zeroIfNull(Long value) {
        return value == null ? 0L : value;
    }
}
