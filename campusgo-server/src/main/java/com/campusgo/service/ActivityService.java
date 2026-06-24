package com.campusgo.service;

import com.campusgo.common.PageResult;
import com.campusgo.dto.ActivityAuditRequest;
import com.campusgo.dto.ActivityDraftRequest;
import com.campusgo.dto.ActivityPageQuery;
import com.campusgo.dto.ActivityUpdateRequest;
import com.campusgo.dto.MyActivityPageQuery;
import com.campusgo.security.AuthenticatedUser;
import com.campusgo.vo.ActivityListVO;
import com.campusgo.vo.ActivityVO;
import com.campusgo.vo.MyActivityDetailVO;
import com.campusgo.vo.MyActivityVO;

public interface ActivityService {

    PageResult<ActivityListVO> listPublished(ActivityPageQuery query);

    ActivityVO saveDraft(ActivityDraftRequest request, AuthenticatedUser currentUser);

    ActivityVO update(Long activityId, ActivityUpdateRequest request, AuthenticatedUser currentUser);

    ActivityVO submitForAudit(Long activityId, AuthenticatedUser currentUser);

    ActivityVO approve(Long activityId, ActivityAuditRequest request, AuthenticatedUser currentUser);

    ActivityVO audit(Long activityId, ActivityAuditRequest request, AuthenticatedUser currentUser);

    ActivityVO getPublishedDetail(Long activityId);

    PageResult<MyActivityVO> listMine(MyActivityPageQuery query, AuthenticatedUser currentUser);

    MyActivityDetailVO getMineDetail(Long activityId, AuthenticatedUser currentUser);
}
