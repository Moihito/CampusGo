package com.campusgo.vo;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ActivityStatisticsVO {

    private Long activityId;

    private String activityTitle;

    private Integer activityStatus;

    private Integer maxParticipants;

    private Integer registrationCount;

    private Integer checkInCount;

    private Integer remainingSlots;

    private BigDecimal registrationRate;

    private BigDecimal checkInRate;

    private Long registeredCount;

    private Long cancelledCount;

    private Long waitlistedCount;

    private Long invalidCount;

    private Long scanCheckInCount;

    private Long manualCheckInCount;

    private List<RecentCheckInVO> recentCheckIns;
}
