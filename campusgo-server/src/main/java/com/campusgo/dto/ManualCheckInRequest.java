package com.campusgo.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class ManualCheckInRequest {

    @NotNull(message = "报名记录不能为空")
    private Long registrationId;

    @Size(max = 255, message = "备注不能超过255个字符")
    private String remark;
}
