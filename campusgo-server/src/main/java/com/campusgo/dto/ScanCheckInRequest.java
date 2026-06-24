package com.campusgo.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class ScanCheckInRequest {

    @NotBlank(message = "二维码内容不能为空")
    @Size(max = 200, message = "二维码内容不能超过200个字符")
    private String qrContent;
}
