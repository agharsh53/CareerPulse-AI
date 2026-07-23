package com.careerpulse.careerpulse_backend.controller;

import com.careerpulse.careerpulse_backend.dto.request.ForgotPasswordRequest;
import com.careerpulse.careerpulse_backend.dto.request.LoginRequest;
import com.careerpulse.careerpulse_backend.dto.request.RefreshTokenRequest;
import com.careerpulse.careerpulse_backend.dto.request.RegisterRequest;
import com.careerpulse.careerpulse_backend.dto.response.ApiResponse;
import com.careerpulse.careerpulse_backend.dto.response.AuthResponse;
import com.careerpulse.careerpulse_backend.service.AuthService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
@Tag(name = "Authentication", description = "Registration, login, token refresh, logout")
public class AuthController {

    private final AuthService authService;

    @PostMapping("/register")
    @Operation(summary = "Register a new user")
    public ResponseEntity<AuthResponse> register(@Valid @RequestBody RegisterRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(authService.register(request));
    }

    @PostMapping("/login")
    @Operation(summary = "Log in and receive access + refresh tokens")
    public ResponseEntity<AuthResponse> login(@Valid @RequestBody LoginRequest request) {
        return ResponseEntity.ok(authService.login(request));
    }

    @PostMapping("/refresh")
    @Operation(summary = "Exchange a valid refresh token for a new token pair")
    public ResponseEntity<AuthResponse> refresh(@Valid @RequestBody RefreshTokenRequest request) {
        return ResponseEntity.ok(authService.refresh(request));
    }

    @PostMapping("/logout")
    @Operation(summary = "Invalidate the current user's refresh token")
    public ResponseEntity<ApiResponse> logout(Authentication authentication) {
        authService.logout(authentication.getName());
        return ResponseEntity.ok(ApiResponse.builder()
                .success(true)
                .message("Logged out successfully")
                .build());
    }

    @PostMapping("/forgot-password")
    @Operation(summary = "Request a password reset (structure only in this phase)")
    public ResponseEntity<ApiResponse> forgotPassword(@Valid @RequestBody ForgotPasswordRequest request) {
        authService.forgotPassword(request);
        // Deliberately generic message — never confirm/deny whether an
        // email is registered.
        return ResponseEntity.ok(ApiResponse.builder()
                .success(true)
                .message("If an account with that email exists, password reset instructions have been sent")
                .build());
    }
}
