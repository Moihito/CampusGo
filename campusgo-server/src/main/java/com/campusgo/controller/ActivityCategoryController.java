package com.campusgo.controller;

import com.campusgo.common.ApiResponse;
import com.campusgo.entity.ActivityCategory;
import com.campusgo.service.ActivityCategoryService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/categories")
public class ActivityCategoryController {

    private final ActivityCategoryService activityCategoryService;

    public ActivityCategoryController(ActivityCategoryService activityCategoryService) {
        this.activityCategoryService = activityCategoryService;
    }

    @GetMapping
    public ApiResponse<List<ActivityCategory>> listCategories() {
        return ApiResponse.success(activityCategoryService.getEnabledCategories());
    }
}
