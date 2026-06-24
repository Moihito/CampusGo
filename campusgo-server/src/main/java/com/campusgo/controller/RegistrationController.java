package com.campusgo.controller;

import com.campusgo.common.ApiResponse;
import com.campusgo.common.PageResult;
import com.campusgo.dto.CancelRegistrationRequest;
import com.campusgo.dto.RegistrationPageQuery;
import com.campusgo.security.AuthenticatedUser;
import com.campusgo.service.CheckInService;
import com.campusgo.service.RegistrationService;
import com.campusgo.vo.MyCheckInStatusVO;
import com.campusgo.vo.RegistrationDetailVO;
import com.campusgo.vo.RegistrationVO;
import jakarta.validation.Valid;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
public class RegistrationController {

    private final RegistrationService registrationService;

    private final CheckInService checkInService;

    public RegistrationController(RegistrationService registrationService, CheckInService checkInService) {
        this.registrationService = registrationService;
        this.checkInService = checkInService;
    }

    @PostMapping("/activities/{activityId}/registrations")
    public ApiResponse<RegistrationVO> register(
            @PathVariable Long activityId,
            Authentication authentication
    ) {
        return ApiResponse.success(registrationService.register(activityId, currentUser(authentication).getUserId()));
    }

    @PostMapping("/registrations/{registrationId}/cancel")
    public ApiResponse<RegistrationVO> cancelRegistration(
            @PathVariable Long registrationId,
            @Valid @RequestBody(required = false) CancelRegistrationRequest request,
            Authentication authentication
    ) {
        return ApiResponse.success(registrationService.cancelRegistration(
                registrationId,
                request,
                currentUser(authentication).getUserId()
        ));
    }

    @GetMapping("/registrations/my")
    public ApiResponse<PageResult<RegistrationVO>> getMyRegistrationPage(
            @Valid @ModelAttribute RegistrationPageQuery query,
            Authentication authentication
    ) {
        return ApiResponse.success(registrationService.getMyRegistrationPage(query, currentUser(authentication).getUserId()));
    }

    @GetMapping("/registrations/{registrationId}")
    public ApiResponse<RegistrationDetailVO> getMyRegistrationDetail(
            @PathVariable Long registrationId,
            Authentication authentication
    ) {
        return ApiResponse.success(registrationService.getMyRegistrationDetail(
                registrationId,
                currentUser(authentication).getUserId()
        ));
    }

    @GetMapping(value = "/registrations/{registrationId}/qrcode", produces = MediaType.IMAGE_PNG_VALUE)
    public ResponseEntity<byte[]> getRegistrationQrCode(
            @PathVariable Long registrationId,
            Authentication authentication
    ) {
        return ResponseEntity.ok()
                .contentType(MediaType.IMAGE_PNG)
                .body(checkInService.generateQrCode(registrationId, currentUser(authentication).getUserId()));
    }

    @GetMapping("/registrations/{registrationId}/check-in-status")
    public ApiResponse<MyCheckInStatusVO> getMyCheckInStatus(
            @PathVariable Long registrationId,
            Authentication authentication
    ) {
        return ApiResponse.success(checkInService.getMyCheckInStatus(registrationId, currentUser(authentication).getUserId()));
    }

    @GetMapping("/activities/{activityId}/registration")
    public ApiResponse<RegistrationVO> getRegistrationByActivityId(
            @PathVariable Long activityId,
            Authentication authentication
    ) {
        return ApiResponse.success(registrationService.getRegistrationByActivityId(
                activityId,
                currentUser(authentication).getUserId()
        ));
    }

    private AuthenticatedUser currentUser(Authentication authentication) {
        return (AuthenticatedUser) authentication.getPrincipal();
    }
}
