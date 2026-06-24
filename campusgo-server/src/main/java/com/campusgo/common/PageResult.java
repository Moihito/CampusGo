package com.campusgo.common;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class PageResult<T> {

    private Long total;

    private Long pageNum;

    private Long pageSize;

    private Long pages;

    private List<T> records;
}
