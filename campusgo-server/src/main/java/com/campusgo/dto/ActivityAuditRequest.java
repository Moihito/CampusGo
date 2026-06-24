package com.campusgo.dto;

import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class ActivityAuditRequest {

    private Boolean approved;

    @Size(max = 255, message = "审核备注不能超过255个字符")
    private String remark;

    @Size(max = 255, message = "审核备注不能超过255个字符")
    private String auditRemark;
}
