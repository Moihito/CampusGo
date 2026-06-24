package com.campusgo.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
@TableName("check_in_record")
public class CheckInRecord {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long registrationId;

    private Long activityId;

    private Long userId;

    private Long operatorId;

    private Integer checkInType;

    private LocalDateTime checkInTime;

    private String remark;

    private LocalDateTime createTime;

    private LocalDateTime updateTime;
}
