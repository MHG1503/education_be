package com.mhgjoker.education.security;

import com.mhgjoker.education.security.common.utils.JwtTokenUtils;
import com.mhgjoker.education.security.model.JwtUser;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.authority.SimpleGrantedAuthority;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class JwtTokenUtilsTests {

    private final JwtTokenUtils jwtTokenUtils = new JwtTokenUtils(
            "test-only-jwt-secret-that-is-at-least-thirty-two-bytes-long");

    private final JwtUser user = new JwtUser(
            1L, "Student", "student", "student@example.com", "password", true,
            List.of(new SimpleGrantedAuthority("ROLE_STUDENT"))
    );

    @Test
    void createsSeparatedAccessAndRefreshTokens() {
        String accessToken = jwtTokenUtils.createAccessToken(user);
        String refreshToken = jwtTokenUtils.createRefreshToken(user);

        assertTrue(jwtTokenUtils.isAccessToken(accessToken));
        assertFalse(jwtTokenUtils.isRefreshToken(accessToken));
        assertTrue(jwtTokenUtils.isRefreshToken(refreshToken));
        assertFalse(jwtTokenUtils.isAccessToken(refreshToken));
        assertEquals("student@example.com", jwtTokenUtils.extractUsername(accessToken));
    }
}
