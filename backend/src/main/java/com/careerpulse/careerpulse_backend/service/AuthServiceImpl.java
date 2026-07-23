package com.careerpulse.careerpulse_backend.service;

import com.careerpulse.careerpulse_backend.dto.request.ForgotPasswordRequest;
import com.careerpulse.careerpulse_backend.dto.request.LoginRequest;
import com.careerpulse.careerpulse_backend.dto.request.RefreshTokenRequest;
import com.careerpulse.careerpulse_backend.dto.request.RegisterRequest;
import com.careerpulse.careerpulse_backend.dto.response.AuthResponse;
import com.careerpulse.careerpulse_backend.entity.Role;
import com.careerpulse.careerpulse_backend.entity.User;
import com.careerpulse.careerpulse_backend.exception.EmailAlreadyExistsException;
import com.careerpulse.careerpulse_backend.exception.InvalidCredentialsException;
import com.careerpulse.careerpulse_backend.exception.InvalidTokenException;
import com.careerpulse.careerpulse_backend.repository.UserRepository;
import com.careerpulse.careerpulse_backend.security.JwtUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Slf4j
public class AuthServiceImpl implements AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtUtil jwtUtil;

    @Override
    @Transactional
    public AuthResponse register(RegisterRequest request) {
        if (userRepository.existsByEmail(request.getEmail())) {
            throw new EmailAlreadyExistsException(request.getEmail());
        }

        User user = User.builder()
                .name(request.getName())
                .email(request.getEmail())
                .passwordHash(passwordEncoder.encode(request.getPassword()))
                .role(Role.USER)
                .active(true)
                .build();

        String accessToken = jwtUtil.generateAccessToken(user, user.getRole().name());
        String refreshToken = jwtUtil.generateRefreshToken(user, user.getRole().name());
        user.setRefreshToken(refreshToken);

        userRepository.save(user);
        log.info("New user registered: {}", user.getEmail());

        return toAuthResponse(user, accessToken, refreshToken);
    }

    @Override
    @Transactional
    public AuthResponse login(LoginRequest request) {
        try {
            authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(request.getEmail(), request.getPassword()));
        } catch (Exception ex) {
            throw new InvalidCredentialsException();
        }

        User user = userRepository.findByEmail(request.getEmail())
                .orElseThrow(InvalidCredentialsException::new);

        if (!user.isActive()) {
            throw new InvalidCredentialsException();
        }

        String accessToken = jwtUtil.generateAccessToken(user, user.getRole().name());
        String refreshToken = jwtUtil.generateRefreshToken(user, user.getRole().name());
        user.setRefreshToken(refreshToken);
        userRepository.save(user);

        return toAuthResponse(user, accessToken, refreshToken);
    }

    @Override
    @Transactional
    public AuthResponse refresh(RefreshTokenRequest request) {
        String token = request.getRefreshToken();

        if (!jwtUtil.isRefreshToken(token)) {
            throw new InvalidTokenException("Provided token is not a valid refresh token");
        }

        String email = jwtUtil.extractEmail(token);

        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new InvalidTokenException("Refresh token does not match any user"));

        if (user.getRefreshToken() == null || !user.getRefreshToken().equals(token)) {
            throw new InvalidTokenException("Refresh token has been revoked or superseded");
        }

        if (!jwtUtil.isTokenValid(token, user)) {
            throw new InvalidTokenException("Refresh token is expired or invalid");
        }

        String newAccessToken = jwtUtil.generateAccessToken(user, user.getRole().name());
        String newRefreshToken = jwtUtil.generateRefreshToken(user, user.getRole().name());
        user.setRefreshToken(newRefreshToken);
        userRepository.save(user);

        return toAuthResponse(user, newAccessToken, newRefreshToken);
    }

    @Override
    @Transactional
    public void logout(String email) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(InvalidCredentialsException::new);
        user.setRefreshToken(null);
        userRepository.save(user);
        log.info("User logged out: {}", email);
    }

    @Override
    public void forgotPassword(ForgotPasswordRequest request) {
        // Structure only for this phase, per the project plan.
        // Future implementation: generate a time-limited reset token,
        // email it to the user, and expose a separate reset-password
        // endpoint that consumes it. Intentionally not implemented here
        // so as not to silently reveal whether an email is registered.
        log.info("Password reset requested for: {}", request.getEmail());
    }

    private AuthResponse toAuthResponse(User user, String accessToken, String refreshToken) {
        return AuthResponse.builder()
                .accessToken(accessToken)
                .refreshToken(refreshToken)
                .tokenType("Bearer")
                .userId(user.getId())
                .name(user.getName())
                .email(user.getEmail())
                .role(user.getRole().name())
                .build();
    }
}
