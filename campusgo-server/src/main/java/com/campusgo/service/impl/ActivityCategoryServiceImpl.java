package com.campusgo.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.campusgo.entity.ActivityCategory;
import com.campusgo.mapper.ActivityCategoryMapper;
import com.campusgo.service.ActivityCategoryService;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class ActivityCategoryServiceImpl implements ActivityCategoryService {

    private final ActivityCategoryMapper activityCategoryMapper;

    public ActivityCategoryServiceImpl(ActivityCategoryMapper activityCategoryMapper) {
        this.activityCategoryMapper = activityCategoryMapper;
    }

    @Override
    public List<ActivityCategory> getEnabledCategories() {
        return activityCategoryMapper.selectList(Wrappers.<ActivityCategory>lambdaQuery()
                .eq(ActivityCategory::getStatus, 1)
                .orderByAsc(ActivityCategory::getSortOrder)
                .orderByAsc(ActivityCategory::getId));
    }
}
