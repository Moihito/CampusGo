package com.campusgo.controller;

import com.campusgo.common.ApiResponse;
import com.campusgo.common.PageResult;
import com.campusgo.dto.ActivityAuditRequest;
import com.campusgo.dto.ActivityDraftRequest;
import com.campusgo.dto.ActivityPageQuery;
import com.campusgo.dto.ActivityUpdateRequest;
import com.campusgo.dto.MyActivityPageQuery;
import com.campusgo.security.AuthenticatedUser;
import com.campusgo.service.ActivityService;
import com.campusgo.vo.ActivityListVO;
import com.campusgo.vo.ActivityVO;
import com.campusgo.vo.MyActivityDetailVO;
import com.campusgo.vo.MyActivityVO;
import jakarta.validation.Valid;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
public class ActivityController {

    private final ActivityService activityService;

    public ActivityController(ActivityService activityService) {
        this.activityService = activityService;
    }

    @GetMapping("/activities")
    public ApiResponse<PageResult<ActivityListVO>> listPublished(@Valid @ModelAttribute ActivityPageQuery query) {
        return ApiResponse.success(activityService.listPublished(query));
    }

    @PostMapping("/activities/drafts")
    public ApiResponse<ActivityVO> saveDraft(
            @Valid @RequestBody ActivityDraftRequest request,
            Authentication authentication
    ) {
        return ApiResponse.success(activityService.saveDraft(request, currentUser(authentication)));
    }

    @PutMapping("/activities/{id}")
    public ApiResponse<ActivityVO> update(
            @PathVariable Long id,
            @Valid @RequestBody ActivityUpdateRequest request,
            Authentication authentication
    ) {
        return ApiResponse.success(activityService.update(id, request, currentUser(authentication)));
    }

    @PostMapping("/activities/{id}/submit")
    public ApiResponse<ActivityVO> submitForAudit(
            @PathVariable Long id,
            Authentication authentication
    ) {
        return ApiResponse.success(activityService.submitForAudit(id, currentUser(authentication)));
    }

    @PostMapping("/admin/activities/{id}/approve")
    public ApiResponse<ActivityVO> approve(
            @PathVariable Long id,
            @Valid @RequestBody(required = false) ActivityAuditRequest request,
            Authentication authentication
    ) {
        return ApiResponse.success(activityService.approve(id, request, currentUser(authentication)));
    }

    @PostMapping("/admin/activities/{id}/audit")
    public ApiResponse<ActivityVO> audit(
            @PathVariable Long id,
            @Valid @RequestBody ActivityAuditRequest request,
            Authentication authentication
    ) {
        return ApiResponse.success(activityService.audit(id, request, currentUser(authentication)));
    }

    @GetMapping("/activities/my")
    public ApiResponse<PageResult<MyActivityVO>> listMine(
            @Valid @ModelAttribute MyActivityPageQuery query,
            Authentication authentication
    ) {
        return ApiResponse.success(activityService.listMine(query, currentUser(authentication)));
    }

    @GetMapping("/activities/my/{id}")
    public ApiResponse<MyActivityDetailVO> getMineDetail(
            @PathVariable Long id,
            Authentication authentication
    ) {
        return ApiResponse.success(activityService.getMineDetail(id, currentUser(authentication)));
    }

    @GetMapping("/activities/{id}")
    public ApiResponse<ActivityVO> getPublishedDetail(@PathVariable Long id) {
        return ApiResponse.success(activityService.getPublishedDetail(id));
    }

    private AuthenticatedUser currentUser(Authentication authentication) {
        return (AuthenticatedUser) authentication.getPrincipal();
    }
}
