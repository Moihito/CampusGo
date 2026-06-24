package com.campusgo.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.campusgo.common.ResultCode;
import com.campusgo.dto.LoginRequest;
import com.campusgo.dto.RegisterRequest;
import com.campusgo.entity.SysRole;
import com.campusgo.entity.SysUser;
import com.campusgo.entity.SysUserRole;
import com.campusgo.exception.BusinessException;
import com.campusgo.mapper.SysRoleMapper;
import com.campusgo.mapper.SysUserMapper;
import com.campusgo.mapper.SysUserRoleMapper;
import com.campusgo.security.JwtTokenProvider;
import com.campusgo.service.AuthService;
import com.campusgo.vo.CurrentUserVO;
import com.campusgo.vo.LoginVO;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class AuthServiceImpl implements AuthService {

    private static final String STUDENT_ROLE_CODE = "STUDENT";

    private final SysUserMapper sysUserMapper;

    private final SysRoleMapper sysRoleMapper;

    private final SysUserRoleMapper sysUserRoleMapper;

    private final PasswordEncoder passwordEncoder;

    private final JwtTokenProvider jwtTokenProvider;

    public AuthServiceImpl(
            SysUserMapper sysUserMapper,
            SysRoleMapper sysRoleMapper,
            SysUserRoleMapper sysUserRoleMapper,
            PasswordEncoder passwordEncoder,
            JwtTokenProvider jwtTokenProvider
    ) {
        this.sysUserMapper = sysUserMapper;
        this.sysRoleMapper = sysRoleMapper;
        this.sysUserRoleMapper = sysUserRoleMapper;
        this.passwordEncoder = passwordEncoder;
        this.jwtTokenProvider = jwtTokenProvider;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public CurrentUserVO register(RegisterRequest request) {
        assertRegisterUnique(request);

        SysRole studentRole = sysRoleMapper.selectOne(Wrappers.<SysRole>lambdaQuery()
                .eq(SysRole::getRoleCode, STUDENT_ROLE_CODE)
                .eq(SysRole::getStatus, 1)
                .last("LIMIT 1"));
        if (studentRole == null) {
            throw new BusinessException(ResultCode.INTERNAL_ERROR, "默认学生角色不存在");
        }

        SysUser user = new SysUser();
        user.setUsername(request.getUsername());
        user.setPassword(passwordEncoder.encode(request.getPassword()));
        user.setRealName(request.getRealName());
        user.setStudentNo(request.getStudentNo());
        user.setEmail(normalizeOptionalText(request.getEmail()));
        user.setPhone(normalizeOptionalText(request.getPhone()));
        user.setStatus(1);

        try {
            sysUserMapper.insert(user);

            SysUserRole userRole = new SysUserRole();
            userRole.setUserId(user.getId());
            userRole.setRoleId(studentRole.getId());
            sysUserRoleMapper.insert(userRole);
        } catch (DuplicateKeyException ex) {
            throw duplicateRegisterException(ex);
        }

        return toCurrentUserVO(user, List.of(STUDENT_ROLE_CODE));
    }

    @Override
    public LoginVO login(LoginRequest request) {
        SysUser user = sysUserMapper.selectByUsername(request.getUsername());
        if (user == null || !Integer.valueOf(1).equals(user.getStatus())
                || !passwordEncoder.matches(request.getPassword(), user.getPassword())) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "用户名或密码错误");
        }

        List<String> roles = sysUserMapper.selectRoleCodesByUserId(user.getId());
        String token = jwtTokenProvider.generateToken(user.getId(), user.getUsername(), roles);

        user.setLastLoginTime(LocalDateTime.now());
        sysUserMapper.updateById(user);

        return new LoginVO(token, "Bearer", jwtTokenProvider.getExpiration(), toCurrentUserVO(user, roles));
    }

    @Override
    public CurrentUserVO getCurrentUser(Long userId) {
        SysUser user = sysUserMapper.selectById(userId);
        if (user == null || !Integer.valueOf(1).equals(user.getStatus())) {
            throw new BusinessException(ResultCode.UNAUTHORIZED);
        }
        List<String> roles = sysUserMapper.selectRoleCodesByUserId(user.getId());
        return toCurrentUserVO(user, roles);
    }

    private void assertRegisterUnique(RegisterRequest request) {
        if (sysUserMapper.selectCount(Wrappers.<SysUser>lambdaQuery()
                .eq(SysUser::getUsername, request.getUsername())) > 0) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "用户名已存在");
        }
        if (sysUserMapper.selectCount(Wrappers.<SysUser>lambdaQuery()
                .eq(SysUser::getStudentNo, request.getStudentNo())) > 0) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "学号已存在");
        }
        if (StringUtils.hasText(request.getEmail()) && sysUserMapper.selectCount(Wrappers.<SysUser>lambdaQuery()
                .eq(SysUser::getEmail, request.getEmail())) > 0) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "邮箱已存在");
        }
    }

    private BusinessException duplicateRegisterException(DuplicateKeyException ex) {
        String message = ex.getMostSpecificCause() == null ? "" : ex.getMostSpecificCause().getMessage();
        if (message.contains("uk_username")) {
            return new BusinessException(ResultCode.BAD_REQUEST, "用户名已存在");
        }
        if (message.contains("uk_student_no")) {
            return new BusinessException(ResultCode.BAD_REQUEST, "学号已存在");
        }
        if (message.contains("uk_email")) {
            return new BusinessException(ResultCode.BAD_REQUEST, "邮箱已存在");
        }
        return new BusinessException(ResultCode.BAD_REQUEST, "注册信息已存在");
    }

    private String normalizeOptionalText(String value) {
        return StringUtils.hasText(value) ? value.trim() : null;
    }

    private CurrentUserVO toCurrentUserVO(SysUser user, List<String> roles) {
        return new CurrentUserVO(
                user.getId(),
                user.getUsername(),
                user.getRealName(),
                user.getStudentNo(),
                user.getEmail(),
                user.getAvatar(),
                roles
        );
    }
}
