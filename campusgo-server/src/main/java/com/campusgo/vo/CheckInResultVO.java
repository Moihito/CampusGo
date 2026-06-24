package com.campusgo.vo;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class CheckInResultVO {

    private Long registrationId;

    private String registrationNo;

    private String attendeeName;

    private String studentNo;

    private LocalDateTime checkInTime;

    private Integer checkInType;

    private String checkInTypeText;

    private String message;
}
