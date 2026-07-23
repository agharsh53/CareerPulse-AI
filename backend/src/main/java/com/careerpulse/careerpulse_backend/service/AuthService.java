package com.careerpulse.careerpulse_backend.service;

import com.careerpulse.careerpulse_backend.dto.request.ForgotPasswordRequest;
import com.careerpulse.careerpulse_backend.dto.request.LoginRequest;
import com.careerpulse.careerpulse_backend.dto.request.RefreshTokenRequest;
import com.careerpulse.careerpulse_backend.dto.request.RegisterRequest;
import com.careerpulse.careerpulse_backend.dto.response.AuthResponse;

public interface AuthService {

    AuthResponse register(RegisterRequest request);

    AuthResponse login(LoginRequest request);

    AuthResponse refresh(RefreshTokenRequest request);

    void logout(String email);

    void forgotPassword(ForgotPasswordRequest request);
}
