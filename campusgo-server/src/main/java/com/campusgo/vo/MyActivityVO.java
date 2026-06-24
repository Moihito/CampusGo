package com.campusgo.vo;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class MyActivityVO {

    private Long id;

    private String title;

    private String summary;

    private Long categoryId;

    private String categoryName;

    private Long organizerId;

    private String organizerName;

    private Integer status;

    private String statusText;

    private Integer registrationCount;

    private Integer checkInCount;

    private String auditRemark;

    private LocalDateTime activityStartTime;

    private LocalDateTime activityEndTime;

    private LocalDateTime publishTime;

    private LocalDateTime createTime;

    private LocalDateTime updateTime;
}
