package com.campusgo.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.campusgo.common.ActivityStatus;
import com.campusgo.common.CheckInType;
import com.campusgo.common.PageResult;
import com.campusgo.common.RegistrationStatus;
import com.campusgo.common.ResultCode;
import com.campusgo.dto.CheckInPageQuery;
import com.campusgo.entity.Activity;
import com.campusgo.entity.ActivityRegistration;
import com.campusgo.entity.CheckInRecord;
import com.campusgo.entity.SysUser;
import com.campusgo.exception.BusinessException;
import com.campusgo.mapper.ActivityMapper;
import com.campusgo.mapper.ActivityRegistrationMapper;
import com.campusgo.mapper.CheckInRecordMapper;
import com.campusgo.mapper.SysUserMapper;
import com.campusgo.security.CheckInProperties;
import com.campusgo.service.CheckInService;
import com.campusgo.service.QrCodeService;
import com.campusgo.vo.CheckInRecordVO;
import com.campusgo.vo.CheckInResultVO;
import com.campusgo.vo.MyCheckInStatusVO;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class CheckInServiceImpl implements CheckInService {

    private static final String QR_PREFIX = "CG1:";

    private static final String ROLE_ORGANIZER = "ORGANIZER";

    private static final String ROLE_ADMIN = "ADMIN";

    private final ActivityRegistrationMapper registrationMapper;

    private final CheckInRecordMapper checkInRecordMapper;

    private final ActivityMapper activityMapper;

    private final SysUserMapper sysUserMapper;

    private final QrCodeService qrCodeService;

    private final CheckInProperties checkInProperties;

    public CheckInServiceImpl(
            ActivityRegistrationMapper registrationMapper,
            CheckInRecordMapper checkInRecordMapper,
            ActivityMapper activityMapper,
            SysUserMapper sysUserMapper,
            QrCodeService qrCodeService,
            CheckInProperties checkInProperties
    ) {
        this.registrationMapper = registrationMapper;
        this.checkInRecordMapper = checkInRecordMapper;
        this.activityMapper = activityMapper;
        this.sysUserMapper = sysUserMapper;
        this.qrCodeService = qrCodeService;
        this.checkInProperties = checkInProperties;
    }

    @Override
    public byte[] generateQrCode(Long registrationId, Long currentUserId) {
        ActivityRegistration registration = requireOwnRegistration(registrationId, currentUserId);
        if (!RegistrationStatus.REGISTERED.getCode().equals(registration.getStatus())) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "当前报名状态不可生成二维码");
        }
        Activity activity = requireActivity(registration.getActivityId());
        if (!isCheckInActivityStatus(activity)) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "当前活动状态不可生成二维码");
        }
        return qrCodeService.generatePng(QR_PREFIX + registration.getQrToken());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public CheckInResultVO scanCheckIn(Long activityId, String qrContent, Long operatorId) {
        String token = parseQrContent(qrContent);
        ActivityRegistration registration = registrationMapper.selectOne(Wrappers.<ActivityRegistration>lambdaQuery()
                .eq(ActivityRegistration::getQrToken, token)
                .last("LIMIT 1"));
        if (registration == null) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "无效的二维码凭证");
        }
        if (!registration.getActivityId().equals(activityId)) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "该凭证不属于当前活动");
        }
        return doCheckIn(activityId, registration, null, operatorId, CheckInType.SCAN);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public CheckInResultVO manualCheckIn(Long activityId, Long registrationId, String remark, Long operatorId) {
        ActivityRegistration registration = registrationMapper.selectById(registrationId);
        if (registration == null || !registration.getActivityId().equals(activityId)) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "报名记录不存在或不属于当前活动");
        }
        return doCheckIn(activityId, registration, remark, operatorId, CheckInType.MANUAL);
    }

    @Override
    public PageResult<CheckInRecordVO> getActivityCheckInPage(Long activityId, CheckInPageQuery query, Long currentUserId) {
        validateCheckInType(query.getCheckInType());
        Activity activity = requireActivity(activityId);
        requireCheckInPermission(activity, currentUserId);

        LambdaQueryWrapper<CheckInRecord> wrapper = Wrappers.<CheckInRecord>lambdaQuery()
                .eq(CheckInRecord::getActivityId, activityId)
                .eq(query.getCheckInType() != null, CheckInRecord::getCheckInType, query.getCheckInType())
                .orderByDesc(CheckInRecord::getCheckInTime)
                .orderByDesc(CheckInRecord::getId);

        if (StringUtils.hasText(query.getKeyword())) {
            List<Long> registrationIds = findRegistrationIdsByKeyword(activityId, query.getKeyword().trim());
            if (registrationIds.isEmpty()) {
                return new PageResult<>(0L, query.getPageNum(), query.getPageSize(), 0L, List.of());
            }
            wrapper.in(CheckInRecord::getRegistrationId, registrationIds);
        }

        IPage<CheckInRecord> page = checkInRecordMapper.selectPage(
                new Page<>(query.getPageNum(), query.getPageSize()),
                wrapper
        );
        List<CheckInRecordVO> records = page.getRecords().stream().map(this::toRecordVO).toList();
        return new PageResult<>(page.getTotal(), page.getCurrent(), page.getSize(), page.getPages(), records);
    }

    @Override
    public MyCheckInStatusVO getMyCheckInStatus(Long registrationId, Long currentUserId) {
        ActivityRegistration registration = requireOwnRegistration(registrationId, currentUserId);
        CheckInRecord record = checkInRecordMapper.selectOne(Wrappers.<CheckInRecord>lambdaQuery()
                .eq(CheckInRecord::getRegistrationId, registration.getId())
                .last("LIMIT 1"));
        if (record == null) {
            return new MyCheckInStatusVO(registrationId, false, null, null, null);
        }
        return new MyCheckInStatusVO(
                registrationId,
                true,
                record.getCheckInTime(),
                record.getCheckInType(),
                CheckInType.displayNameOf(record.getCheckInType())
        );
    }

    private CheckInResultVO doCheckIn(
            Long activityId,
            ActivityRegistration registration,
            String remark,
            Long operatorId,
            CheckInType checkInType
    ) {
        Activity activity = requireActivity(activityId);
        requireCheckInPermission(activity, operatorId);
        validateCheckInAllowed(activity);
        if (!RegistrationStatus.REGISTERED.getCode().equals(registration.getStatus())) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "当前报名状态不可签到");
        }

        CheckInRecord record = new CheckInRecord();
        record.setRegistrationId(registration.getId());
        record.setActivityId(activityId);
        record.setUserId(registration.getUserId());
        record.setOperatorId(operatorId);
        record.setCheckInType(checkInType.getCode());
        record.setCheckInTime(LocalDateTime.now());
        record.setRemark(normalizeOptionalText(remark));

        try {
            checkInRecordMapper.insert(record);
            activityMapper.increaseCheckInCount(activityId);
        } catch (DuplicateKeyException ex) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "该报名记录已签到");
        }
        return toResultVO(record, registration);
    }

    private void validateCheckInAllowed(Activity activity) {
        if (!isCheckInActivityStatus(activity)) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "当前活动状态不可签到");
        }
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime start = activity.getActivityStartTime().minusMinutes(checkInProperties.getEarlyMinutes());
        LocalDateTime end = activity.getActivityEndTime().plusMinutes(checkInProperties.getLateMinutes());
        if (now.isBefore(start) || now.isAfter(end)) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "当前不在签到时间范围内");
        }
    }

    private boolean isCheckInActivityStatus(Activity activity) {
        return ActivityStatus.PUBLISHED.getCode().equals(activity.getStatus())
                || ActivityStatus.IN_PROGRESS.getCode().equals(activity.getStatus());
    }

    private void requireCheckInPermission(Activity activity, Long operatorId) {
        List<String> roles = sysUserMapper.selectRoleCodesByUserId(operatorId);
        if (roles.contains(ROLE_ADMIN)) {
            return;
        }
        if (roles.contains(ROLE_ORGANIZER) && activity.getOrganizerId().equals(operatorId)) {
            return;
        }
        throw new BusinessException(ResultCode.FORBIDDEN);
    }

    private String parseQrContent(String qrContent) {
        if (!StringUtils.hasText(qrContent) || !qrContent.startsWith(QR_PREFIX)) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "无效的二维码凭证");
        }
        String token = qrContent.substring(QR_PREFIX.length()).trim();
        if (!StringUtils.hasText(token)) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "无效的二维码凭证");
        }
        return token;
    }

    private void validateCheckInType(Integer checkInType) {
        if (checkInType != null && CheckInType.fromCode(checkInType).isEmpty()) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "签到方式不合法");
        }
    }

    private ActivityRegistration requireOwnRegistration(Long registrationId, Long currentUserId) {
        ActivityRegistration registration = registrationMapper.selectById(registrationId);
        if (registration == null || !registration.getUserId().equals(currentUserId)) {
            throw new BusinessException(ResultCode.FORBIDDEN);
        }
        return registration;
    }

    private Activity requireActivity(Long activityId) {
        Activity activity = activityMapper.selectById(activityId);
        if (activity == null) {
            throw new BusinessException(ResultCode.NOT_FOUND);
        }
        return activity;
    }

    private List<Long> findRegistrationIdsByKeyword(Long activityId, String keyword) {
        List<Long> matchedUserIds = sysUserMapper.selectList(Wrappers.<SysUser>lambdaQuery()
                        .like(SysUser::getRealName, keyword)
                        .or()
                        .like(SysUser::getStudentNo, keyword))
                .stream()
                .map(SysUser::getId)
                .toList();
        LambdaQueryWrapper<ActivityRegistration> wrapper = Wrappers.<ActivityRegistration>lambdaQuery()
                .eq(ActivityRegistration::getActivityId, activityId)
                .and(nested -> nested.like(ActivityRegistration::getRegistrationNo, keyword)
                        .or(!matchedUserIds.isEmpty(), condition -> condition.in(ActivityRegistration::getUserId, matchedUserIds)));
        return registrationMapper.selectList(wrapper).stream().map(ActivityRegistration::getId).toList();
    }

    private CheckInResultVO toResultVO(CheckInRecord record, ActivityRegistration registration) {
        SysUser attendee = sysUserMapper.selectById(registration.getUserId());
        return new CheckInResultVO(
                registration.getId(),
                registration.getRegistrationNo(),
                attendee == null ? null : attendee.getRealName(),
                attendee == null ? null : attendee.getStudentNo(),
                record.getCheckInTime(),
                record.getCheckInType(),
                CheckInType.displayNameOf(record.getCheckInType()),
                "签到成功"
        );
    }

    private CheckInRecordVO toRecordVO(CheckInRecord record) {
        ActivityRegistration registration = registrationMapper.selectById(record.getRegistrationId());
        SysUser attendee = registration == null ? null : sysUserMapper.selectById(registration.getUserId());
        SysUser operator = sysUserMapper.selectById(record.getOperatorId());
        return new CheckInRecordVO(
                record.getId(),
                record.getRegistrationId(),
                registration == null ? null : registration.getRegistrationNo(),
                attendee == null ? null : attendee.getRealName(),
                attendee == null ? null : attendee.getStudentNo(),
                record.getCheckInType(),
                CheckInType.displayNameOf(record.getCheckInType()),
                record.getCheckInTime(),
                operator == null ? null : operator.getRealName(),
                record.getRemark()
        );
    }

    private String normalizeOptionalText(String value) {
        return StringUtils.hasText(value) ? value.trim() : null;
    }
}
