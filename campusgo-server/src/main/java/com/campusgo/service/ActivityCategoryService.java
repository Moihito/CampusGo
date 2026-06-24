package com.campusgo.service;

import com.campusgo.entity.ActivityCategory;

import java.util.List;

public interface ActivityCategoryService {

    List<ActivityCategory> getEnabledCategories();
}
