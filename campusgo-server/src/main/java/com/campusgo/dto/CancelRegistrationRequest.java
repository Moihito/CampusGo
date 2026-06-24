package com.campusgo.dto;

import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class CancelRegistrationRequest {

    @Size(max = 255, message = "取消原因不能超过255个字符")
    private String reason;
}
