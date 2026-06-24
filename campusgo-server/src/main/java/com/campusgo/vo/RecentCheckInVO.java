package com.campusgo.vo;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class RecentCheckInVO {

    private String attendeeName;

    private String studentNo;

    private String registrationNo;

    private Integer checkInType;

    private String checkInTypeText;

    private LocalDateTime checkInTime;
}
