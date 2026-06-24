package com.campusgo.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.campusgo.common.ActivityStatus;
import com.campusgo.common.PageResult;
import com.campusgo.common.RegistrationStatus;
import com.campusgo.common.ResultCode;
import com.campusgo.dto.CancelRegistrationRequest;
import com.campusgo.dto.RegistrationPageQuery;
import com.campusgo.entity.Activity;
import com.campusgo.entity.ActivityCategory;
import com.campusgo.entity.ActivityRegistration;
import com.campusgo.exception.BusinessException;
import com.campusgo.mapper.ActivityCategoryMapper;
import com.campusgo.mapper.ActivityMapper;
import com.campusgo.mapper.ActivityRegistrationMapper;
import com.campusgo.service.RegistrationService;
import com.campusgo.vo.RegistrationDetailVO;
import com.campusgo.vo.RegistrationVO;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Base64;
import java.util.List;
import java.util.UUID;

@Service
public class RegistrationServiceImpl implements RegistrationService {

    private static final int TOKEN_BYTES = 32;

    private static final int GENERATE_RETRY_LIMIT = 5;

    private static final DateTimeFormatter REGISTRATION_NO_TIME_FORMAT =
            DateTimeFormatter.ofPattern("yyyyMMddHHmmss");

    private final ActivityRegistrationMapper registrationMapper;

    private final ActivityMapper activityMapper;

    private final ActivityCategoryMapper categoryMapper;

    private final SecureRandom secureRandom = new SecureRandom();

    public RegistrationServiceImpl(
            ActivityRegistrationMapper registrationMapper,
            ActivityMapper activityMapper,
            ActivityCategoryMapper categoryMapper
    ) {
        this.registrationMapper = registrationMapper;
        this.activityMapper = activityMapper;
        this.categoryMapper = categoryMapper;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public RegistrationVO register(Long activityId, Long currentUserId) {
        Activity activity = requireActivity(activityId);
        validateRegisterable(activity, currentUserId);

        ActivityRegistration existing = findByActivityAndUser(activityId, currentUserId);
        if (existing != null && RegistrationStatus.REGISTERED.getCode().equals(existing.getStatus())) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "您已报名该活动");
        }

        occupyQuota(activityId);

        ActivityRegistration registration = existing == null ? new ActivityRegistration() : existing;
        registration.setActivityId(activityId);
        registration.setUserId(currentUserId);
        registration.setStatus(RegistrationStatus.REGISTERED.getCode());
        registration.setCancelReason(null);
        registration.setCancelTime(null);

        saveRegisteredRecordWithRetry(registration, existing == null);
        return toVO(registrationMapper.selectById(registration.getId()), activityMapper.selectById(activityId));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public RegistrationVO cancelRegistration(Long registrationId, CancelRegistrationRequest request, Long currentUserId) {
        ActivityRegistration registration = requireOwnRegistration(registrationId, currentUserId);
        if (!RegistrationStatus.REGISTERED.getCode().equals(registration.getStatus())) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "当前报名状态不可取消");
        }

        Activity activity = requireActivity(registration.getActivityId());
        if (ActivityStatus.CANCELLED.getCode().equals(activity.getStatus())
                || ActivityStatus.FINISHED.getCode().equals(activity.getStatus())) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "当前活动状态不允许取消报名");
        }
        if (!LocalDateTime.now().isBefore(activity.getActivityStartTime())) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "活动开始后不可取消报名");
        }

        String reason = request == null ? null : normalizeOptionalText(request.getReason());
        int affected = registrationMapper.cancelRegistered(
                registrationId,
                currentUserId,
                reason,
                LocalDateTime.now(),
                RegistrationStatus.REGISTERED.getCode(),
                RegistrationStatus.CANCELLED.getCode()
        );
        if (affected == 0) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "当前报名状态不可取消");
        }
        activityMapper.releaseRegistrationQuota(activity.getId());
        return toVO(registrationMapper.selectById(registrationId), activityMapper.selectById(activity.getId()));
    }

    @Override
    public PageResult<RegistrationVO> getMyRegistrationPage(RegistrationPageQuery query, Long currentUserId) {
        validateRegistrationStatus(query.getStatus());
        LambdaQueryWrapper<ActivityRegistration> wrapper = Wrappers.<ActivityRegistration>lambdaQuery()
                .eq(ActivityRegistration::getUserId, currentUserId)
                .eq(query.getStatus() != null, ActivityRegistration::getStatus, query.getStatus())
                .orderByDesc(ActivityRegistration::getCreateTime)
                .orderByDesc(ActivityRegistration::getId);

        if (StringUtils.hasText(query.getKeyword())) {
            List<Long> activityIds = activityMapper.selectList(Wrappers.<Activity>lambdaQuery()
                            .like(Activity::getTitle, query.getKeyword().trim()))
                    .stream()
                    .map(Activity::getId)
                    .toList();
            if (activityIds.isEmpty()) {
                return new PageResult<>(0L, query.getPageNum(), query.getPageSize(), 0L, List.of());
            }
            wrapper.in(ActivityRegistration::getActivityId, activityIds);
        }

        IPage<ActivityRegistration> page = registrationMapper.selectPage(
                new Page<>(query.getPageNum(), query.getPageSize()),
                wrapper
        );
        List<RegistrationVO> records = page.getRecords().stream()
                .map(registration -> toVO(registration, activityMapper.selectById(registration.getActivityId())))
                .toList();
        return new PageResult<>(page.getTotal(), page.getCurrent(), page.getSize(), page.getPages(), records);
    }

    @Override
    public RegistrationDetailVO getMyRegistrationDetail(Long registrationId, Long currentUserId) {
        ActivityRegistration registration = requireOwnRegistration(registrationId, currentUserId);
        Activity activity = requireActivity(registration.getActivityId());
        return toDetailVO(registration, activity);
    }

    @Override
    public RegistrationVO getRegistrationByActivityId(Long activityId, Long currentUserId) {
        ActivityRegistration registration = findByActivityAndUser(activityId, currentUserId);
        if (registration == null) {
            return null;
        }
        Activity activity = activityMapper.selectById(registration.getActivityId());
        if (activity == null) {
            return null;
        }
        return toVO(registration, activity);
    }

    private void validateRegisterable(Activity activity, Long currentUserId) {
        if (!ActivityStatus.PUBLISHED.getCode().equals(activity.getStatus())) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "当前活动不可报名");
        }
        if (activity.getOrganizerId().equals(currentUserId)) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "不能报名自己创建的活动");
        }
        LocalDateTime now = LocalDateTime.now();
        if (now.isBefore(activity.getRegistrationStartTime())) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "活动报名尚未开始");
        }
        if (!now.isBefore(activity.getRegistrationEndTime())) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "活动报名已截止");
        }
        if (!now.isBefore(activity.getActivityEndTime())) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "活动已结束");
        }
    }

    private void occupyQuota(Long activityId) {
        int affected = activityMapper.occupyRegistrationQuota(activityId);
        if (affected == 0) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "活动名额已满");
        }
    }

    private void saveRegisteredRecordWithRetry(ActivityRegistration registration, boolean insert) {
        for (int i = 0; i < GENERATE_RETRY_LIMIT; i++) {
            registration.setRegistrationNo(generateRegistrationNo());
            registration.setQrToken(generateQrToken());
            try {
                if (insert) {
                    registrationMapper.insert(registration);
                } else {
                    registrationMapper.updateById(registration);
                }
                return;
            } catch (DuplicateKeyException ex) {
                if (isActivityUserConflict(ex)) {
                    throw new BusinessException(ResultCode.BAD_REQUEST, "您已报名该活动");
                }
                if (i == GENERATE_RETRY_LIMIT - 1) {
                    throw ex;
                }
            }
        }
    }

    private boolean isActivityUserConflict(DuplicateKeyException ex) {
        String message = ex.getMostSpecificCause() == null ? "" : ex.getMostSpecificCause().getMessage();
        return message.contains("uk_activity_user");
    }

    private ActivityRegistration requireOwnRegistration(Long registrationId, Long currentUserId) {
        ActivityRegistration registration = registrationMapper.selectById(registrationId);
        if (registration == null || !registration.getUserId().equals(currentUserId)) {
            throw new BusinessException(ResultCode.NOT_FOUND);
        }
        return registration;
    }

    private Activity requireActivity(Long activityId) {
        Activity activity = activityMapper.selectById(activityId);
        if (activity == null) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "活动不存在");
        }
        return activity;
    }

    private ActivityRegistration findByActivityAndUser(Long activityId, Long userId) {
        return registrationMapper.selectOne(Wrappers.<ActivityRegistration>lambdaQuery()
                .eq(ActivityRegistration::getActivityId, activityId)
                .eq(ActivityRegistration::getUserId, userId)
                .last("LIMIT 1"));
    }

    private void validateRegistrationStatus(Integer status) {
        if (status != null && RegistrationStatus.fromCode(status).isEmpty()) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "报名状态不合法");
        }
    }

    private String generateRegistrationNo() {
        String suffix = UUID.randomUUID().toString().replace("-", "").substring(0, 8).toUpperCase();
        return "CG" + LocalDateTime.now().format(REGISTRATION_NO_TIME_FORMAT) + suffix;
    }

    private String generateQrToken() {
        byte[] bytes = new byte[TOKEN_BYTES];
        secureRandom.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    private RegistrationVO toVO(ActivityRegistration registration, Activity activity) {
        ActivityCategory category = categoryMapper.selectById(activity.getCategoryId());
        boolean canCancel = RegistrationStatus.REGISTERED.getCode().equals(registration.getStatus())
                && LocalDateTime.now().isBefore(activity.getActivityStartTime())
                && !ActivityStatus.CANCELLED.getCode().equals(activity.getStatus())
                && !ActivityStatus.FINISHED.getCode().equals(activity.getStatus());
        boolean canShowQrCode = RegistrationStatus.REGISTERED.getCode().equals(registration.getStatus());
        return new RegistrationVO(
                registration.getId(),
                registration.getRegistrationNo(),
                "/api/registrations/" + registration.getId() + "/qrcode",
                registration.getStatus(),
                RegistrationStatus.displayNameOf(registration.getStatus()),
                registration.getCreateTime(),
                registration.getCancelReason(),
                registration.getCancelTime(),
                activity.getId(),
                activity.getTitle(),
                activity.getCoverImage(),
                category == null ? null : category.getCategoryName(),
                activity.getOrganizerName(),
                activity.getLocation(),
                activity.getRegistrationStartTime(),
                activity.getRegistrationEndTime(),
                activity.getActivityStartTime(),
                activity.getActivityEndTime(),
                activity.getMaxParticipants(),
                activity.getRegistrationCount(),
                activity.getStatus(),
                ActivityStatus.textOf(activity.getStatus()),
                canCancel,
                canShowQrCode
        );
    }

    private RegistrationDetailVO toDetailVO(ActivityRegistration registration, Activity activity) {
        RegistrationVO base = toVO(registration, activity);
        RegistrationDetailVO detail = new RegistrationDetailVO();
        detail.setId(base.getId());
        detail.setRegistrationNo(base.getRegistrationNo());
        detail.setQrCodeUrl(base.getQrCodeUrl());
        detail.setRegistrationStatus(base.getRegistrationStatus());
        detail.setRegistrationStatusText(base.getRegistrationStatusText());
        detail.setRegistrationTime(base.getRegistrationTime());
        detail.setCancelReason(base.getCancelReason());
        detail.setCancelTime(base.getCancelTime());
        detail.setActivityId(base.getActivityId());
        detail.setActivityTitle(base.getActivityTitle());
        detail.setCoverImage(base.getCoverImage());
        detail.setCategoryName(base.getCategoryName());
        detail.setOrganizerName(base.getOrganizerName());
        detail.setLocation(base.getLocation());
        detail.setRegistrationStartTime(base.getRegistrationStartTime());
        detail.setRegistrationEndTime(base.getRegistrationEndTime());
        detail.setActivityStartTime(base.getActivityStartTime());
        detail.setActivityEndTime(base.getActivityEndTime());
        detail.setMaxParticipants(base.getMaxParticipants());
        detail.setRegistrationCount(base.getRegistrationCount());
        detail.setActivityStatus(base.getActivityStatus());
        detail.setActivityStatusText(base.getActivityStatusText());
        detail.setCanCancel(base.getCanCancel());
        detail.setCanShowQrCode(base.getCanShowQrCode());
        detail.setActivityContent(activity.getContent());
        return detail;
    }

    private String normalizeOptionalText(String value) {
        return StringUtils.hasText(value) ? value.trim() : null;
    }
}
