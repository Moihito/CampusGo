package com.campusgo.vo;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class CheckInRecordVO {

    private Long id;

    private Long registrationId;

    private String registrationNo;

    private String attendeeName;

    private String studentNo;

    private Integer checkInType;

    private String checkInTypeText;

    private LocalDateTime checkInTime;

    private String operatorName;

    private String remark;
}
