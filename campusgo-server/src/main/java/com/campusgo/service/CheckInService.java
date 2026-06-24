package com.campusgo.service;

import com.campusgo.common.PageResult;
import com.campusgo.dto.CheckInPageQuery;
import com.campusgo.vo.CheckInRecordVO;
import com.campusgo.vo.CheckInResultVO;
import com.campusgo.vo.MyCheckInStatusVO;

public interface CheckInService {

    byte[] generateQrCode(Long registrationId, Long currentUserId);

    CheckInResultVO scanCheckIn(Long activityId, String qrContent, Long operatorId);

    CheckInResultVO manualCheckIn(Long activityId, Long registrationId, String remark, Long operatorId);

    PageResult<CheckInRecordVO> getActivityCheckInPage(Long activityId, CheckInPageQuery query, Long currentUserId);

    MyCheckInStatusVO getMyCheckInStatus(Long registrationId, Long currentUserId);
}
