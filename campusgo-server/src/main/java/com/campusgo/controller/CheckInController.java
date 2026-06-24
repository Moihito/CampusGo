package com.campusgo.controller;

import com.campusgo.common.ApiResponse;
import com.campusgo.common.PageResult;
import com.campusgo.dto.CheckInPageQuery;
import com.campusgo.dto.ManualCheckInRequest;
import com.campusgo.dto.ScanCheckInRequest;
import com.campusgo.security.AuthenticatedUser;
import com.campusgo.service.CheckInService;
import com.campusgo.vo.CheckInRecordVO;
import com.campusgo.vo.CheckInResultVO;
import jakarta.validation.Valid;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/activities/{activityId}/check-ins")
public class CheckInController {

    private final CheckInService checkInService;

    public CheckInController(CheckInService checkInService) {
        this.checkInService = checkInService;
    }

    @PostMapping("/scan")
    public ApiResponse<CheckInResultVO> scanCheckIn(
            @PathVariable Long activityId,
            @Valid @RequestBody ScanCheckInRequest request,
            Authentication authentication
    ) {
        return ApiResponse.success(checkInService.scanCheckIn(
                activityId,
                request.getQrContent(),
                currentUser(authentication).getUserId()
        ));
    }

    @PostMapping("/manual")
    public ApiResponse<CheckInResultVO> manualCheckIn(
            @PathVariable Long activityId,
            @Valid @RequestBody ManualCheckInRequest request,
            Authentication authentication
    ) {
        return ApiResponse.success(checkInService.manualCheckIn(
                activityId,
                request.getRegistrationId(),
                request.getRemark(),
                currentUser(authentication).getUserId()
        ));
    }

    @GetMapping
    public ApiResponse<PageResult<CheckInRecordVO>> getActivityCheckInPage(
            @PathVariable Long activityId,
            @Valid @ModelAttribute CheckInPageQuery query,
            Authentication authentication
    ) {
        return ApiResponse.success(checkInService.getActivityCheckInPage(
                activityId,
                query,
                currentUser(authentication).getUserId()
        ));
    }

    private AuthenticatedUser currentUser(Authentication authentication) {
        return (AuthenticatedUser) authentication.getPrincipal();
    }
}
