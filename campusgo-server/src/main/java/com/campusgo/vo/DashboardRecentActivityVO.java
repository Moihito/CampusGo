package com.campusgo.vo;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class DashboardRecentActivityVO {

    private Long id;

    private String title;

    private Integer status;

    private String statusText;

    private String creatorName;

    private Integer registrationCount;

    private Integer checkInCount;

    private LocalDateTime createTime;
}
