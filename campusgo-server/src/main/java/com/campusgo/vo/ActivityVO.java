package com.campusgo.vo;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ActivityVO {

    private Long id;

    private String title;

    private String summary;

    private String content;

    private String coverImage;

    private Long categoryId;

    private String categoryName;

    private Long organizerId;

    private String organizerName;

    private String location;

    private LocalDateTime registrationStartTime;

    private LocalDateTime registrationEndTime;

    private LocalDateTime activityStartTime;

    private LocalDateTime activityEndTime;

    private Integer maxParticipants;

    private Integer registrationCount;

    private Integer checkInCount;

    private Integer status;

    private String statusText;

    private String auditRemark;

    private LocalDateTime publishTime;

    private LocalDateTime createTime;

    private LocalDateTime updateTime;
}
