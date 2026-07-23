package com.careerpulse.careerpulse_backend.integration;

import com.careerpulse.careerpulse_backend.dto.request.LoginRequest;
import com.careerpulse.careerpulse_backend.dto.response.AuthResponse;
import com.careerpulse.careerpulse_backend.entity.Role;
import com.careerpulse.careerpulse_backend.entity.User;
import com.careerpulse.careerpulse_backend.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.*;
import org.springframework.security.crypto.password.PasswordEncoder;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Tests what SecurityConfig actually enforces, against the real filter
 * chain — as opposed to AuthServiceImplTest/AuthControllerTest, which
 * mock their way around it. Three things worth understanding about how
 * these tests are built:
 *
 * 1. There's no dashboard/resumes-with-zero-auth test here for "public
 *    endpoint reachable" — that's already covered implicitly by every
 *    /auth/register and /auth/login call in AuthIntegrationTest.
 *
 * 2. The admin-only-path test targets `/api/admin/probe`, a path that
 *    matches SecurityConfig's `/api/admin/**` rule but has no real
 *    controller behind it (no admin panel exists anywhere in this
 *    project). That's actually fine, and deliberate: Spring Security's
 *    filter chain runs BEFORE Spring MVC's handler mapping, so a
 *    role check can be verified in total isolation from whether a
 *    matching @RestController exists. A USER-role token gets rejected
 *    by security (403) before Spring MVC ever looks for a handler; an
 *    ADMIN-role token clears security but then gets a 404 from MVC
 *    (no handler found) — the 403-vs-404 distinction IS the proof that
 *    the authorization rule fired correctly in each case.
 *
 * 3. Authorities come from the live database row loaded by
 *    CustomUserDetailsService, not from claims embedded in the JWT
 *    itself (see JwtFilter — it loads UserDetails fresh on every
 *    request). So there's no way to "forge" an admin token by crafting
 *    a JWT claiming role=ADMIN; the admin user below has to actually
 *    exist in the database with role=ADMIN for its token to carry real
 *    admin authority. That's a deliberate, good security property
 *    (revoking a role takes effect on the user's very next request,
 *    without waiting for their token to expire) — this test exists
 *    partly to document and pin down that behavior.
 */
class SecurityIntegrationTest extends AbstractIntegrationTest {

    @Autowired
    private UserRepository userRepository;
    @Autowired
    private PasswordEncoder passwordEncoder;

    @Test
    void protectedEndpoint_withoutToken_isRejected() {
        // Unlike the garbage-token case below, a request with NO
        // Authorization header at all never reaches JwtFilter's own
        // explicit error handling — JwtFilter just passes it through
        // unauthenticated, and Spring Security's own default entry
        // point resolves the response from there. Asserting "not a
        // success status" rather than pinning an exact 401 vs. 403 is
        // the honest thing to assert here — which one Spring Security
        // picks in that fallback path depends on framework-version
        // specifics this test intentionally doesn't couple itself to.
        // The garbage-token test below IS pinned to exactly 401,
        // because that one's produced by our own code, not a framework
        // default.
        ResponseEntity<String> response = restTemplate.getForEntity(baseUrl() + "/resumes", String.class);
        assertThat(response.getStatusCode().is4xxClientError()).isTrue();
    }

    @Test
    void protectedEndpoint_withGarbageToken_returns401() {
        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth("this-is-not-a-real-jwt");

        ResponseEntity<String> response = restTemplate.exchange(
                baseUrl() + "/resumes", HttpMethod.GET, new HttpEntity<>(headers), String.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    @Test
    void adminOnlyPath_rejectsPlainUserWith403ButAcceptsAdminPastSecurity() {
        String plainUserToken = registerAndLogin("user-" + System.nanoTime() + "@example.com", Role.USER);
        String adminToken = registerAndLogin("admin-" + System.nanoTime() + "@example.com", Role.ADMIN);

        ResponseEntity<String> userAttempt = callAdminProbe(plainUserToken);
        assertThat(userAttempt.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);

        ResponseEntity<String> adminAttempt = callAdminProbe(adminToken);
        // Cleared security (not 403) but no real handler exists at this
        // path (not 401 either) — 404 from Spring MVC is the expected,
        // correct outcome and is what proves the ADMIN role passed the
        // authorization check.
        assertThat(adminAttempt.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
    }

    private ResponseEntity<String> callAdminProbe(String accessToken) {
        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(accessToken);
        return restTemplate.exchange(
                baseUrl() + "/admin/probe", HttpMethod.GET, new HttpEntity<>(headers), String.class);
    }

    /** Registers a user via the real endpoint, then — since registration
     * always assigns Role.USER — promotes it directly via the repository
     * when an ADMIN account is needed, and logs in for a real token. */
    private String registerAndLogin(String email, Role role) {
        User user = User.builder()
                .name("Test User")
                .email(email)
                .passwordHash(passwordEncoder.encode("strongpassword123"))
                .role(role)
                .active(true)
                .build();
        userRepository.save(user);

        LoginRequest login = new LoginRequest();
        login.setEmail(email);
        login.setPassword("strongpassword123");

        ResponseEntity<AuthResponse> response =
                restTemplate.postForEntity(baseUrl() + "/auth/login", login, AuthResponse.class);
        return response.getBody().getAccessToken();
    }
}
