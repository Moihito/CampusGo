package com.campusgo.service;

import com.campusgo.dto.LoginRequest;
import com.campusgo.dto.RegisterRequest;
import com.campusgo.vo.CurrentUserVO;
import com.campusgo.vo.LoginVO;

public interface AuthService {

    CurrentUserVO register(RegisterRequest request);

    LoginVO login(LoginRequest request);

    CurrentUserVO getCurrentUser(Long userId);
}
