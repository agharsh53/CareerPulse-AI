package com.careerpulse.careerpulse_backend.integration;

import com.careerpulse.careerpulse_backend.dto.request.LoginRequest;
import com.careerpulse.careerpulse_backend.dto.request.RefreshTokenRequest;
import com.careerpulse.careerpulse_backend.dto.request.RegisterRequest;
import com.careerpulse.careerpulse_backend.dto.response.AuthResponse;
import org.junit.jupiter.api.Test;
import org.springframework.http.*;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Exercises the full Phase 4 auth flow end to end against a real
 * (Testcontainers) MySQL instance and the real security filter chain —
 * nothing here is mocked. Complements AuthServiceImplTest (which checks
 * the service logic in isolation) by proving the whole stack actually
 * wires together correctly: controller → service → repository → DB,
 * and the resulting token actually works against JwtFilter.
 */
class AuthIntegrationTest extends AbstractIntegrationTest {

    @Test
    void fullAuthFlow_registerThenAccessProtectedEndpointThenLogout() {
        RegisterRequest register = new RegisterRequest();
        register.setName("Ada Lovelace");
        register.setEmail("ada-" + System.nanoTime() + "@example.com");
        register.setPassword("strongpassword123");

        ResponseEntity<AuthResponse> registerResponse =
                restTemplate.postForEntity(baseUrl() + "/auth/register", register, AuthResponse.class);

        assertThat(registerResponse.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        String accessToken = registerResponse.getBody().getAccessToken();
        assertThat(accessToken).isNotBlank();

        // The freshly-issued token should work against a real protected
        // endpoint, proving JwtFilter + CustomUserDetailsService + the
        // real DB row all agree with each other.
        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(accessToken);
        ResponseEntity<String> resumesResponse = restTemplate.exchange(
                baseUrl() + "/resumes", HttpMethod.GET, new HttpEntity<>(headers), String.class);

        assertThat(resumesResponse.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(resumesResponse.getBody()).isEqualTo("[]"); // brand-new user, no resumes yet

        // Logout should invalidate the refresh token server-side.
        ResponseEntity<String> logoutResponse = restTemplate.exchange(
                baseUrl() + "/auth/logout", HttpMethod.POST, new HttpEntity<>(headers), String.class);
        assertThat(logoutResponse.getStatusCode()).isEqualTo(HttpStatus.OK);

        String refreshToken = registerResponse.getBody().getRefreshToken();
        RefreshTokenRequest refreshRequest = new RefreshTokenRequest();
        refreshRequest.setRefreshToken(refreshToken);
        ResponseEntity<String> refreshAfterLogout = restTemplate.postForEntity(
                baseUrl() + "/auth/refresh", refreshRequest, String.class);
        assertThat(refreshAfterLogout.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    @Test
    void login_withWrongPassword_returns401() {
        RegisterRequest register = new RegisterRequest();
        register.setName("Grace Hopper");
        register.setEmail("grace-" + System.nanoTime() + "@example.com");
        register.setPassword("correct-password-123");
        restTemplate.postForEntity(baseUrl() + "/auth/register", register, AuthResponse.class);

        LoginRequest login = new LoginRequest();
        login.setEmail(register.getEmail());
        login.setPassword("wrong-password");

        ResponseEntity<String> response =
                restTemplate.postForEntity(baseUrl() + "/auth/login", login, String.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    @Test
    void register_withDuplicateEmail_returns409() {
        RegisterRequest register = new RegisterRequest();
        register.setName("Grace Hopper");
        register.setEmail("dup-" + System.nanoTime() + "@example.com");
        register.setPassword("strongpassword123");

        restTemplate.postForEntity(baseUrl() + "/auth/register", register, AuthResponse.class);
        ResponseEntity<String> secondAttempt =
                restTemplate.postForEntity(baseUrl() + "/auth/register", register, String.class);

        assertThat(secondAttempt.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
    }

    @Test
    void refresh_issuesWorkingNewAccessToken() {
        RegisterRequest register = new RegisterRequest();
        register.setName("Ada Lovelace");
        register.setEmail("refresh-" + System.nanoTime() + "@example.com");
        register.setPassword("strongpassword123");

        AuthResponse original =
                restTemplate.postForEntity(baseUrl() + "/auth/register", register, AuthResponse.class).getBody();

        RefreshTokenRequest refreshRequest = new RefreshTokenRequest();
        refreshRequest.setRefreshToken(original.getRefreshToken());
        ResponseEntity<AuthResponse> refreshResponse =
                restTemplate.postForEntity(baseUrl() + "/auth/refresh", refreshRequest, AuthResponse.class);

        assertThat(refreshResponse.getStatusCode()).isEqualTo(HttpStatus.OK);
        String newAccessToken = refreshResponse.getBody().getAccessToken();
        assertThat(newAccessToken).isNotEqualTo(original.getAccessToken());

        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(newAccessToken);
        ResponseEntity<String> resumesResponse = restTemplate.exchange(
                baseUrl() + "/resumes", HttpMethod.GET, new HttpEntity<>(headers), String.class);
        assertThat(resumesResponse.getStatusCode()).isEqualTo(HttpStatus.OK);
    }
}
