package com.campusgo.vo;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class RegistrationVO {

    private Long id;

    private String registrationNo;

    private String qrCodeUrl;

    private Integer registrationStatus;

    private String registrationStatusText;

    private LocalDateTime registrationTime;

    private String cancelReason;

    private LocalDateTime cancelTime;

    private Long activityId;

    private String activityTitle;

    private String coverImage;

    private String categoryName;

    private String organizerName;

    private String location;

    private LocalDateTime registrationStartTime;

    private LocalDateTime registrationEndTime;

    private LocalDateTime activityStartTime;

    private LocalDateTime activityEndTime;

    private Integer maxParticipants;

    private Integer registrationCount;

    private Integer activityStatus;

    private String activityStatusText;

    private Boolean canCancel;

    private Boolean canShowQrCode;
}
