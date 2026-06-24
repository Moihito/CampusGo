package com.campusgo.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.Data;

@Data
public class MyActivityPageQuery {

    private Integer status;

    @Min(value = 1, message = "页码不能小于1")
    private Long pageNum = 1L;

    @Min(value = 1, message = "每页条数不能小于1")
    @Max(value = 50, message = "每页条数不能超过50")
    private Long pageSize = 10L;
}
