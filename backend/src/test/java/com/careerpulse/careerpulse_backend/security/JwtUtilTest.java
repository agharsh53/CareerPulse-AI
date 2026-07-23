package com.careerpulse.careerpulse_backend.security;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;

import static org.assertj.core.api.Assertions.assertThat;

class JwtUtilTest {

    private static final String SECRET = "test-only-secret-key-not-for-production-use-1234567890";

    private JwtUtil jwtUtil;
    private UserDetails userDetails;

    @BeforeEach
    void setUp() {
        jwtUtil = new JwtUtil(SECRET, 900_000L, 604_800_000L);
        userDetails = User.withUsername("ada@example.com").password("irrelevant").authorities("ROLE_USER").build();
    }

    @Test
    void generatedAccessToken_carriesCorrectEmailAndRole() {
        String token = jwtUtil.generateAccessToken(userDetails, "USER");

        assertThat(jwtUtil.extractEmail(token)).isEqualTo("ada@example.com");
        assertThat(jwtUtil.extractRole(token)).isEqualTo("USER");
    }

    @Test
    void generatedAccessToken_isTaggedAsAccessTokenOnly() {
        String token = jwtUtil.generateAccessToken(userDetails, "USER");

        assertThat(jwtUtil.isAccessToken(token)).isTrue();
        assertThat(jwtUtil.isRefreshToken(token)).isFalse();
    }

    @Test
    void generatedRefreshToken_isTaggedAsRefreshTokenOnly() {
        String token = jwtUtil.generateRefreshToken(userDetails, "USER");

        assertThat(jwtUtil.isRefreshToken(token)).isTrue();
        assertThat(jwtUtil.isAccessToken(token)).isFalse();
    }

    @Test
    void isTokenValid_trueForMatchingUser() {
        String token = jwtUtil.generateAccessToken(userDetails, "USER");

        assertThat(jwtUtil.isTokenValid(token, userDetails)).isTrue();
    }

    @Test
    void isTokenValid_falseWhenUsernameDoesNotMatch() {
        String token = jwtUtil.generateAccessToken(userDetails, "USER");
        UserDetails someoneElse =
                User.withUsername("mallory@example.com").password("x").authorities("ROLE_USER").build();

        assertThat(jwtUtil.isTokenValid(token, someoneElse)).isFalse();
    }

    @Test
    void isTokenValid_falseForExpiredToken() throws InterruptedException {
        // 1ms expiration — the token is already expired by the time we check it.
        JwtUtil shortLivedJwtUtil = new JwtUtil(SECRET, 1L, 1L);
        String token = shortLivedJwtUtil.generateAccessToken(userDetails, "USER");
        Thread.sleep(20);

        assertThat(shortLivedJwtUtil.isTokenValid(token, userDetails)).isFalse();
    }

    @Test
    void isTokenValid_falseForTamperedToken() {
        String token = jwtUtil.generateAccessToken(userDetails, "USER");
        String tampered = token.substring(0, token.length() - 4) + "abcd";

        assertThat(jwtUtil.isTokenValid(tampered, userDetails)).isFalse();
    }

    @Test
    void isTokenValid_falseForTokenSignedWithDifferentSecret() {
        JwtUtil otherJwtUtil =
                new JwtUtil("a-completely-different-secret-key-1234567890abcdef", 900_000L, 604_800_000L);
        String token = otherJwtUtil.generateAccessToken(userDetails, "USER");

        assertThat(jwtUtil.isTokenValid(token, userDetails)).isFalse();
    }
}
