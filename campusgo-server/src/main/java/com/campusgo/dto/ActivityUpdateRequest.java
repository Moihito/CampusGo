package com.campusgo.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.time.LocalDateTime;

@Data
public class ActivityUpdateRequest {

    @NotBlank(message = "活动标题不能为空")
    @Size(max = 150, message = "活动标题不能超过150个字符")
    private String title;

    @Size(max = 300, message = "活动简介不能超过300个字符")
    private String summary;

    private String content;

    @Size(max = 255, message = "封面图片地址不能超过255个字符")
    private String coverImage;

    @NotNull(message = "活动分类不能为空")
    private Long categoryId;

    @Size(max = 100, message = "主办组织名称不能超过100个字符")
    private String organizerName;

    @NotBlank(message = "活动地点不能为空")
    @Size(max = 200, message = "活动地点不能超过200个字符")
    private String location;

    @NotNull(message = "报名开始时间不能为空")
    private LocalDateTime registrationStartTime;

    @NotNull(message = "报名截止时间不能为空")
    private LocalDateTime registrationEndTime;

    @NotNull(message = "活动开始时间不能为空")
    private LocalDateTime activityStartTime;

    @NotNull(message = "活动结束时间不能为空")
    private LocalDateTime activityEndTime;

    @NotNull(message = "报名上限不能为空")
    @Min(value = 0, message = "报名上限不能小于0")
    private Integer maxParticipants;
}
