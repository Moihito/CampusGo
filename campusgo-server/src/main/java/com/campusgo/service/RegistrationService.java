package com.campusgo.service;

import com.campusgo.common.PageResult;
import com.campusgo.dto.CancelRegistrationRequest;
import com.campusgo.dto.RegistrationPageQuery;
import com.campusgo.vo.RegistrationDetailVO;
import com.campusgo.vo.RegistrationVO;

public interface RegistrationService {

    RegistrationVO register(Long activityId, Long currentUserId);

    RegistrationVO cancelRegistration(Long registrationId, CancelRegistrationRequest request, Long currentUserId);

    PageResult<RegistrationVO> getMyRegistrationPage(RegistrationPageQuery query, Long currentUserId);

    RegistrationDetailVO getMyRegistrationDetail(Long registrationId, Long currentUserId);

    RegistrationVO getRegistrationByActivityId(Long activityId, Long currentUserId);
}
