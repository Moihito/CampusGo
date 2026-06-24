package com.campusgo.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.campusgo.common.ActivityStatus;
import com.campusgo.common.PageResult;
import com.campusgo.common.ResultCode;
import com.campusgo.dto.ActivityAuditRequest;
import com.campusgo.dto.ActivityDraftRequest;
import com.campusgo.dto.ActivityPageQuery;
import com.campusgo.dto.ActivityUpdateRequest;
import com.campusgo.dto.MyActivityPageQuery;
import com.campusgo.entity.Activity;
import com.campusgo.entity.ActivityCategory;
import com.campusgo.entity.SysUser;
import com.campusgo.exception.BusinessException;
import com.campusgo.mapper.ActivityCategoryMapper;
import com.campusgo.mapper.ActivityMapper;
import com.campusgo.mapper.SysUserMapper;
import com.campusgo.security.AuthenticatedUser;
import com.campusgo.service.ActivityService;
import com.campusgo.vo.ActivityListVO;
import com.campusgo.vo.ActivityVO;
import com.campusgo.vo.MyActivityDetailVO;
import com.campusgo.vo.MyActivityVO;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class ActivityServiceImpl implements ActivityService {

    private static final String ROLE_ORGANIZER = "ORGANIZER";

    private static final String ROLE_ADMIN = "ADMIN";

    private final ActivityMapper activityMapper;

    private final ActivityCategoryMapper activityCategoryMapper;

    private final SysUserMapper sysUserMapper;

    public ActivityServiceImpl(
            ActivityMapper activityMapper,
            ActivityCategoryMapper activityCategoryMapper,
            SysUserMapper sysUserMapper
    ) {
        this.activityMapper = activityMapper;
        this.activityCategoryMapper = activityCategoryMapper;
        this.sysUserMapper = sysUserMapper;
    }

    @Override
    public PageResult<ActivityListVO> listPublished(ActivityPageQuery query) {
        LambdaQueryWrapper<Activity> wrapper = Wrappers.<Activity>lambdaQuery()
                .eq(Activity::getStatus, ActivityStatus.PUBLISHED.getCode())
                .eq(query.getCategoryId() != null, Activity::getCategoryId, query.getCategoryId())
                .and(StringUtils.hasText(query.getKeyword()), nested -> nested
                        .like(Activity::getTitle, query.getKeyword().trim())
                        .or()
                        .like(Activity::getSummary, query.getKeyword().trim()))
                .orderByAsc(Activity::getActivityStartTime)
                .orderByAsc(Activity::getId);
        IPage<Activity> page = activityMapper.selectPage(new Page<>(query.getPageNum(), query.getPageSize()), wrapper);
        return toPageResult(page, page.getRecords().stream().map(this::toListVO).toList());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public ActivityVO saveDraft(ActivityDraftRequest request, AuthenticatedUser currentUser) {
        requireAnyRole(currentUser, ROLE_ORGANIZER, ROLE_ADMIN);
        validateSchedule(
                request.getRegistrationStartTime(),
                request.getRegistrationEndTime(),
                request.getActivityStartTime(),
                request.getActivityEndTime()
        );
        ActivityCategory category = requireEnabledCategory(request.getCategoryId());
        SysUser organizer = requireEnabledUser(currentUser.getUserId());

        Activity activity = new Activity();
        applyEditableFields(activity, request, organizer.getRealName());
        activity.setOrganizerId(currentUser.getUserId());
        activity.setRegistrationCount(0);
        activity.setCheckInCount(0);
        activity.setStatus(ActivityStatus.DRAFT.getCode());

        activityMapper.insert(activity);
        return toVO(activity, category);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public ActivityVO update(Long activityId, ActivityUpdateRequest request, AuthenticatedUser currentUser) {
        requireAnyRole(currentUser, ROLE_ORGANIZER, ROLE_ADMIN);
        Activity activity = requireActivity(activityId);
        requireOwnerOrAdmin(activity, currentUser);
        if (!isStatus(activity, ActivityStatus.DRAFT) && !isStatus(activity, ActivityStatus.REJECTED)) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "只有草稿或审核驳回的活动可以编辑");
        }
        validateSchedule(
                request.getRegistrationStartTime(),
                request.getRegistrationEndTime(),
                request.getActivityStartTime(),
                request.getActivityEndTime()
        );
        ActivityCategory category = requireEnabledCategory(request.getCategoryId());
        SysUser organizer = requireEnabledUser(activity.getOrganizerId());

        applyEditableFields(activity, request, organizer.getRealName());
        activityMapper.updateById(activity);
        return toVO(activity, category);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public ActivityVO submitForAudit(Long activityId, AuthenticatedUser currentUser) {
        Activity activity = requireActivity(activityId);
        requireOwnerOrAdmin(activity, currentUser);
        if (!isStatus(activity, ActivityStatus.DRAFT) && !isStatus(activity, ActivityStatus.REJECTED)) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "只有草稿或审核驳回的活动可以提交审核");
        }
        activity.setStatus(ActivityStatus.PENDING_REVIEW.getCode());
        activity.setAuditRemark(null);
        activityMapper.updateById(activity);
        return toVO(activity, requireCategory(activity.getCategoryId()));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public ActivityVO approve(Long activityId, ActivityAuditRequest request, AuthenticatedUser currentUser) {
        ActivityAuditRequest auditRequest = request == null ? new ActivityAuditRequest() : request;
        auditRequest.setApproved(true);
        if (!StringUtils.hasText(auditRequest.getRemark())) {
            auditRequest.setRemark(auditRequest.getAuditRemark());
        }
        return audit(activityId, auditRequest, currentUser);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public ActivityVO audit(Long activityId, ActivityAuditRequest request, AuthenticatedUser currentUser) {
        requireRole(currentUser, ROLE_ADMIN);
        if (request == null || request.getApproved() == null) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "审核结果不能为空");
        }
        Activity activity = requireActivity(activityId);
        if (!isStatus(activity, ActivityStatus.PENDING_REVIEW)) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "只有待审核活动可以审核");
        }

        String remark = normalizeOptionalText(StringUtils.hasText(request.getRemark())
                ? request.getRemark()
                : request.getAuditRemark());
        if (Boolean.TRUE.equals(request.getApproved())) {
            activity.setStatus(ActivityStatus.PUBLISHED.getCode());
            activity.setPublishTime(LocalDateTime.now());
            activity.setAuditRemark(remark);
        } else {
            if (!StringUtils.hasText(remark)) {
                throw new BusinessException(ResultCode.BAD_REQUEST, "审核驳回时必须填写备注");
            }
            activity.setStatus(ActivityStatus.REJECTED.getCode());
            activity.setAuditRemark(remark);
            activity.setPublishTime(null);
        }
        activityMapper.updateById(activity);
        return toVO(activity, requireCategory(activity.getCategoryId()));
    }

    @Override
    public ActivityVO getPublishedDetail(Long activityId) {
        Activity activity = requireActivity(activityId);
        if (!isStatus(activity, ActivityStatus.PUBLISHED)) {
            throw new BusinessException(ResultCode.NOT_FOUND);
        }
        ActivityVO vo = toVO(activity, requireCategory(activity.getCategoryId()));
        vo.setAuditRemark(null);
        return vo;
    }

    @Override
    public PageResult<MyActivityVO> listMine(MyActivityPageQuery query, AuthenticatedUser currentUser) {
        requireAnyRole(currentUser, ROLE_ORGANIZER, ROLE_ADMIN);
        LambdaQueryWrapper<Activity> wrapper = Wrappers.<Activity>lambdaQuery()
                .eq(query.getStatus() != null, Activity::getStatus, query.getStatus())
                .eq(!hasRole(currentUser, ROLE_ADMIN), Activity::getOrganizerId, currentUser.getUserId())
                .orderByDesc(Activity::getCreateTime)
                .orderByDesc(Activity::getId);
        IPage<Activity> page = activityMapper.selectPage(new Page<>(query.getPageNum(), query.getPageSize()), wrapper);
        return toPageResult(page, page.getRecords().stream().map(this::toMyActivityVO).toList());
    }

    @Override
    public MyActivityDetailVO getMineDetail(Long activityId, AuthenticatedUser currentUser) {
        requireAnyRole(currentUser, ROLE_ORGANIZER, ROLE_ADMIN);
        Activity activity = requireActivity(activityId);
        requireOwnerOrAdmin(activity, currentUser);
        return toMyDetailVO(activity, requireCategory(activity.getCategoryId()), currentUser);
    }

    private void applyEditableFields(Activity activity, ActivityDraftRequest request, String defaultOrganizerName) {
        activity.setTitle(request.getTitle());
        activity.setSummary(request.getSummary());
        activity.setContent(request.getContent());
        activity.setCoverImage(request.getCoverImage());
        activity.setCategoryId(request.getCategoryId());
        activity.setOrganizerName(StringUtils.hasText(request.getOrganizerName())
                ? request.getOrganizerName().trim()
                : defaultOrganizerName);
        activity.setLocation(request.getLocation());
        activity.setRegistrationStartTime(request.getRegistrationStartTime());
        activity.setRegistrationEndTime(request.getRegistrationEndTime());
        activity.setActivityStartTime(request.getActivityStartTime());
        activity.setActivityEndTime(request.getActivityEndTime());
        activity.setMaxParticipants(request.getMaxParticipants());
    }

    private void applyEditableFields(Activity activity, ActivityUpdateRequest request, String defaultOrganizerName) {
        activity.setTitle(request.getTitle());
        activity.setSummary(request.getSummary());
        activity.setContent(request.getContent());
        activity.setCoverImage(request.getCoverImage());
        activity.setCategoryId(request.getCategoryId());
        activity.setOrganizerName(StringUtils.hasText(request.getOrganizerName())
                ? request.getOrganizerName().trim()
                : defaultOrganizerName);
        activity.setLocation(request.getLocation());
        activity.setRegistrationStartTime(request.getRegistrationStartTime());
        activity.setRegistrationEndTime(request.getRegistrationEndTime());
        activity.setActivityStartTime(request.getActivityStartTime());
        activity.setActivityEndTime(request.getActivityEndTime());
        activity.setMaxParticipants(request.getMaxParticipants());
    }

    private void validateSchedule(
            LocalDateTime registrationStartTime,
            LocalDateTime registrationEndTime,
            LocalDateTime activityStartTime,
            LocalDateTime activityEndTime
    ) {
        if (!registrationStartTime.isBefore(registrationEndTime)) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "报名开始时间必须早于报名截止时间");
        }
        if (registrationEndTime.isAfter(activityStartTime)) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "报名截止时间不能晚于活动开始时间");
        }
        if (!activityStartTime.isBefore(activityEndTime)) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "活动开始时间必须早于活动结束时间");
        }
        if (activityEndTime.isBefore(LocalDateTime.now())) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "活动结束时间不能早于当前时间");
        }
    }

    private ActivityCategory requireEnabledCategory(Long categoryId) {
        ActivityCategory category = requireCategory(categoryId);
        if (!Integer.valueOf(1).equals(category.getStatus())) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "活动分类已停用");
        }
        return category;
    }

    private ActivityCategory requireCategory(Long categoryId) {
        ActivityCategory category = activityCategoryMapper.selectById(categoryId);
        if (category == null) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "活动分类不存在");
        }
        return category;
    }

    private SysUser requireEnabledUser(Long userId) {
        SysUser user = sysUserMapper.selectById(userId);
        if (user == null || !Integer.valueOf(1).equals(user.getStatus())) {
            throw new BusinessException(ResultCode.UNAUTHORIZED);
        }
        return user;
    }

    private Activity requireActivity(Long activityId) {
        Activity activity = activityMapper.selectById(activityId);
        if (activity == null) {
            throw new BusinessException(ResultCode.NOT_FOUND);
        }
        return activity;
    }

    private void requireOwnerOrAdmin(Activity activity, AuthenticatedUser currentUser) {
        if (hasRole(currentUser, ROLE_ADMIN)) {
            return;
        }
        if (!hasRole(currentUser, ROLE_ORGANIZER) || !activity.getOrganizerId().equals(currentUser.getUserId())) {
            throw new BusinessException(ResultCode.FORBIDDEN);
        }
    }

    private void requireAnyRole(AuthenticatedUser currentUser, String... roles) {
        for (String role : roles) {
            if (hasRole(currentUser, role)) {
                return;
            }
        }
        throw new BusinessException(ResultCode.FORBIDDEN);
    }

    private void requireRole(AuthenticatedUser currentUser, String role) {
        if (!hasRole(currentUser, role)) {
            throw new BusinessException(ResultCode.FORBIDDEN);
        }
    }

    private boolean hasRole(AuthenticatedUser currentUser, String role) {
        return currentUser.getRoles() != null && currentUser.getRoles().contains(role);
    }

    private boolean isStatus(Activity activity, ActivityStatus status) {
        return status.getCode().equals(activity.getStatus());
    }

    private String normalizeOptionalText(String value) {
        return StringUtils.hasText(value) ? value.trim() : null;
    }

    private <T> PageResult<T> toPageResult(IPage<Activity> page, List<T> records) {
        return new PageResult<>(page.getTotal(), page.getCurrent(), page.getSize(), page.getPages(), records);
    }

    private ActivityListVO toListVO(Activity activity) {
        ActivityCategory category = requireCategory(activity.getCategoryId());
        return new ActivityListVO(
                activity.getId(),
                activity.getTitle(),
                activity.getSummary(),
                activity.getCoverImage(),
                activity.getCategoryId(),
                category.getCategoryName(),
                activity.getOrganizerName(),
                activity.getLocation(),
                activity.getRegistrationStartTime(),
                activity.getRegistrationEndTime(),
                activity.getActivityStartTime(),
                activity.getActivityEndTime(),
                activity.getMaxParticipants(),
                activity.getRegistrationCount(),
                activity.getStatus(),
                ActivityStatus.textOf(activity.getStatus())
        );
    }

    private MyActivityVO toMyActivityVO(Activity activity) {
        ActivityCategory category = requireCategory(activity.getCategoryId());
        return new MyActivityVO(
                activity.getId(),
                activity.getTitle(),
                activity.getSummary(),
                activity.getCategoryId(),
                category.getCategoryName(),
                activity.getOrganizerId(),
                activity.getOrganizerName(),
                activity.getStatus(),
                ActivityStatus.textOf(activity.getStatus()),
                activity.getRegistrationCount(),
                activity.getCheckInCount(),
                activity.getAuditRemark(),
                activity.getActivityStartTime(),
                activity.getActivityEndTime(),
                activity.getPublishTime(),
                activity.getCreateTime(),
                activity.getUpdateTime()
        );
    }

    private ActivityVO toVO(Activity activity, ActivityCategory category) {
        return new ActivityVO(
                activity.getId(),
                activity.getTitle(),
                activity.getSummary(),
                activity.getContent(),
                activity.getCoverImage(),
                activity.getCategoryId(),
                category.getCategoryName(),
                activity.getOrganizerId(),
                activity.getOrganizerName(),
                activity.getLocation(),
                activity.getRegistrationStartTime(),
                activity.getRegistrationEndTime(),
                activity.getActivityStartTime(),
                activity.getActivityEndTime(),
                activity.getMaxParticipants(),
                activity.getRegistrationCount(),
                activity.getCheckInCount(),
                activity.getStatus(),
                ActivityStatus.textOf(activity.getStatus()),
                activity.getAuditRemark(),
                activity.getPublishTime(),
                activity.getCreateTime(),
                activity.getUpdateTime()
        );
    }

    private MyActivityDetailVO toMyDetailVO(Activity activity, ActivityCategory category, AuthenticatedUser currentUser) {
        ActivityVO base = toVO(activity, category);
        MyActivityDetailVO detail = new MyActivityDetailVO();
        detail.setId(base.getId());
        detail.setTitle(base.getTitle());
        detail.setSummary(base.getSummary());
        detail.setContent(base.getContent());
        detail.setCoverImage(base.getCoverImage());
        detail.setCategoryId(base.getCategoryId());
        detail.setCategoryName(base.getCategoryName());
        detail.setOrganizerId(base.getOrganizerId());
        detail.setOrganizerName(base.getOrganizerName());
        detail.setLocation(base.getLocation());
        detail.setRegistrationStartTime(base.getRegistrationStartTime());
        detail.setRegistrationEndTime(base.getRegistrationEndTime());
        detail.setActivityStartTime(base.getActivityStartTime());
        detail.setActivityEndTime(base.getActivityEndTime());
        detail.setMaxParticipants(base.getMaxParticipants());
        detail.setRegistrationCount(base.getRegistrationCount());
        detail.setCheckInCount(base.getCheckInCount());
        detail.setStatus(base.getStatus());
        detail.setStatusText(base.getStatusText());
        detail.setAuditRemark(base.getAuditRemark());
        detail.setPublishTime(base.getPublishTime());
        detail.setCreateTime(base.getCreateTime());
        detail.setUpdateTime(base.getUpdateTime());
        boolean ownerOrAdmin = hasRole(currentUser, ROLE_ADMIN) || activity.getOrganizerId().equals(currentUser.getUserId());
        detail.setCanEdit(ownerOrAdmin && (isStatus(activity, ActivityStatus.DRAFT) || isStatus(activity, ActivityStatus.REJECTED)));
        detail.setCanSubmit(ownerOrAdmin && (isStatus(activity, ActivityStatus.DRAFT) || isStatus(activity, ActivityStatus.REJECTED)));
        detail.setCanAudit(hasRole(currentUser, ROLE_ADMIN) && isStatus(activity, ActivityStatus.PENDING_REVIEW));
        return detail;
    }
}
