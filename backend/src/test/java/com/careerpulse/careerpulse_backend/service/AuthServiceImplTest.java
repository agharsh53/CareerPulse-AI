package com.careerpulse.careerpulse_backend.service;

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
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthServiceImplTest {

    @Mock
    private UserRepository userRepository;
    @Mock
    private PasswordEncoder passwordEncoder;
    @Mock
    private AuthenticationManager authenticationManager;
    @Mock
    private JwtUtil jwtUtil;

    @InjectMocks
    private AuthServiceImpl authService;

    private User existingUser;

    @BeforeEach
    void setUp() {
        existingUser = User.builder()
                .id(1L)
                .name("Ada Lovelace")
                .email("ada@example.com")
                .passwordHash("hashed-password")
                .role(Role.USER)
                .active(true)
                .build();
    }

    // ---- register ----

    @Test
    void register_savesNewUserAndReturnsTokenPair() {
        RegisterRequest request = new RegisterRequest();
        request.setName("Ada Lovelace");
        request.setEmail("ada@example.com");
        request.setPassword("strongpassword123");

        when(userRepository.existsByEmail("ada@example.com")).thenReturn(false);
        when(passwordEncoder.encode("strongpassword123")).thenReturn("hashed-password");
        when(jwtUtil.generateAccessToken(any(), eq("USER"))).thenReturn("access-token");
        when(jwtUtil.generateRefreshToken(any(), eq("USER"))).thenReturn("refresh-token");
        when(userRepository.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));

        AuthResponse response = authService.register(request);

        assertThat(response.getAccessToken()).isEqualTo("access-token");
        assertThat(response.getRefreshToken()).isEqualTo("refresh-token");
        assertThat(response.getEmail()).isEqualTo("ada@example.com");
        assertThat(response.getRole()).isEqualTo("USER");

        ArgumentCaptor<User> savedUser = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(savedUser.capture());
        assertThat(savedUser.getValue().getPasswordHash()).isEqualTo("hashed-password");
        assertThat(savedUser.getValue().getRole()).isEqualTo(Role.USER);
    }

    @Test
    void register_throwsWhenEmailAlreadyExists() {
        RegisterRequest request = new RegisterRequest();
        request.setName("Ada Lovelace");
        request.setEmail("ada@example.com");
        request.setPassword("strongpassword123");

        when(userRepository.existsByEmail("ada@example.com")).thenReturn(true);

        assertThatThrownBy(() -> authService.register(request))
                .isInstanceOf(EmailAlreadyExistsException.class);

        verify(userRepository, never()).save(any());
    }

    // ---- login ----

    @Test
    void login_returnsTokenPairForValidCredentials() {
        LoginRequest request = new LoginRequest();
        request.setEmail("ada@example.com");
        request.setPassword("correct-password");

        when(userRepository.findByEmail("ada@example.com")).thenReturn(Optional.of(existingUser));
        when(jwtUtil.generateAccessToken(any(), eq("USER"))).thenReturn("access-token");
        when(jwtUtil.generateRefreshToken(any(), eq("USER"))).thenReturn("refresh-token");
        when(userRepository.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));

        AuthResponse response = authService.login(request);

        assertThat(response.getAccessToken()).isEqualTo("access-token");
        verify(authenticationManager).authenticate(any());
    }

    @Test
    void login_throwsInvalidCredentialsWhenAuthenticationManagerRejects() {
        LoginRequest request = new LoginRequest();
        request.setEmail("ada@example.com");
        request.setPassword("wrong-password");

        when(authenticationManager.authenticate(any())).thenThrow(new BadCredentialsException("bad"));

        assertThatThrownBy(() -> authService.login(request))
                .isInstanceOf(InvalidCredentialsException.class);
    }

    @Test
    void login_throwsInvalidCredentialsWhenAccountIsInactive() {
        existingUser.setActive(false);
        LoginRequest request = new LoginRequest();
        request.setEmail("ada@example.com");
        request.setPassword("correct-password");

        when(userRepository.findByEmail("ada@example.com")).thenReturn(Optional.of(existingUser));

        assertThatThrownBy(() -> authService.login(request))
                .isInstanceOf(InvalidCredentialsException.class);
    }

    // ---- refresh ----

    @Test
    void refresh_issuesNewTokenPairForValidRefreshToken() {
        existingUser.setRefreshToken("old-refresh-token");
        RefreshTokenRequest request = new RefreshTokenRequest();
        request.setRefreshToken("old-refresh-token");

        when(jwtUtil.isRefreshToken("old-refresh-token")).thenReturn(true);
        when(jwtUtil.extractEmail("old-refresh-token")).thenReturn("ada@example.com");
        when(userRepository.findByEmail("ada@example.com")).thenReturn(Optional.of(existingUser));
        when(jwtUtil.isTokenValid("old-refresh-token", existingUser)).thenReturn(true);
        when(jwtUtil.generateAccessToken(any(), eq("USER"))).thenReturn("new-access-token");
        when(jwtUtil.generateRefreshToken(any(), eq("USER"))).thenReturn("new-refresh-token");
        when(userRepository.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));

        AuthResponse response = authService.refresh(request);

        assertThat(response.getAccessToken()).isEqualTo("new-access-token");
        assertThat(response.getRefreshToken()).isEqualTo("new-refresh-token");
    }

    @Test
    void refresh_rejectsAnAccessTokenPresentedAsARefreshToken() {
        RefreshTokenRequest request = new RefreshTokenRequest();
        request.setRefreshToken("actually-an-access-token");

        when(jwtUtil.isRefreshToken("actually-an-access-token")).thenReturn(false);

        assertThatThrownBy(() -> authService.refresh(request))
                .isInstanceOf(InvalidTokenException.class);

        verify(userRepository, never()).findByEmail(anyString());
    }

    @Test
    void refresh_rejectsTokenThatDoesNotMatchTheStoredOne() {
        existingUser.setRefreshToken("the-current-valid-refresh-token");
        RefreshTokenRequest request = new RefreshTokenRequest();
        request.setRefreshToken("a-superseded-refresh-token");

        when(jwtUtil.isRefreshToken("a-superseded-refresh-token")).thenReturn(true);
        when(jwtUtil.extractEmail("a-superseded-refresh-token")).thenReturn("ada@example.com");
        when(userRepository.findByEmail("ada@example.com")).thenReturn(Optional.of(existingUser));

        assertThatThrownBy(() -> authService.refresh(request))
                .isInstanceOf(InvalidTokenException.class);
    }

    // ---- logout ----

    @Test
    void logout_clearsStoredRefreshToken() {
        existingUser.setRefreshToken("some-refresh-token");
        when(userRepository.findByEmail("ada@example.com")).thenReturn(Optional.of(existingUser));
        when(userRepository.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));

        authService.logout("ada@example.com");

        ArgumentCaptor<User> savedUser = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(savedUser.capture());
        assertThat(savedUser.getValue().getRefreshToken()).isNull();
    }
}
