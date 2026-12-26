package com.example.SARVAM_AI_HACK.security;

import com.example.SARVAM_AI_HACK.entity.Business;
import com.example.SARVAM_AI_HACK.entity.User;
import com.example.SARVAM_AI_HACK.entity.UserRole;
import io.jsonwebtoken.JwtException;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class JwtServiceTest {

    private static final String TEST_SECRET = "test-secret-key-that-is-at-least-32-bytes-long";

    @Test
    void generateAndParseAccessTokenPreservesClaims() {
        JwtService jwtService = new JwtService(new JwtProperties(TEST_SECRET, 900_000L, 1_209_600_000L));

        Business business = new Business();
        business.setId(UUID.randomUUID());

        User user = new User();
        user.setId(UUID.randomUUID());
        user.setBusiness(business);
        user.setEmail("buyer@example.com");
        user.setRole(UserRole.USER);

        String token = jwtService.generateAccessToken(user);
        AuthenticatedUser parsed = jwtService.parseAccessToken(token);

        assertEquals(user.getId(), parsed.id());
        assertEquals(business.getId(), parsed.businessId());
        assertEquals("buyer@example.com", parsed.email());
        assertEquals(UserRole.USER, parsed.role());
        assertEquals(900L, jwtService.getAccessTokenExpirationSeconds());
    }

    @Test
    void parseRejectsTamperedToken() {
        JwtService jwtService = new JwtService(new JwtProperties(TEST_SECRET, 900_000L, 1_209_600_000L));

        assertThrows(JwtException.class, () -> jwtService.parseAccessToken("invalid.token.value"));
    }

    @Test
    void constructorRejectsShortSecret() {
        assertThrows(
                IllegalStateException.class,
                () -> new JwtService(new JwtProperties("short-secret", 900_000L, 1_209_600_000L))
        );
    }
}
