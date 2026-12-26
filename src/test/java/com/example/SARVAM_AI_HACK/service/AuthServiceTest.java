package com.example.SARVAM_AI_HACK.service;

import com.example.SARVAM_AI_HACK.dto.auth.LoginRequest;
import com.example.SARVAM_AI_HACK.dto.auth.RegisterRequest;
import com.example.SARVAM_AI_HACK.dto.auth.SessionResponse;
import com.example.SARVAM_AI_HACK.dto.user.UserResponse;
import com.example.SARVAM_AI_HACK.entity.Business;
import com.example.SARVAM_AI_HACK.entity.User;
import com.example.SARVAM_AI_HACK.entity.UserRole;
import com.example.SARVAM_AI_HACK.entity.UserStatus;
import com.example.SARVAM_AI_HACK.exception.ConflictException;
import com.example.SARVAM_AI_HACK.exception.UnauthorizedException;
import com.example.SARVAM_AI_HACK.repository.BusinessRepository;
import com.example.SARVAM_AI_HACK.repository.UserRepository;
import com.example.SARVAM_AI_HACK.security.JwtProperties;
import com.example.SARVAM_AI_HACK.security.JwtService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class AuthServiceTest {

    private BusinessRepository businessRepository;
    private UserRepository userRepository;
    private PasswordEncoder passwordEncoder;
    private JwtService jwtService;
    private AuthService authService;

    @BeforeEach
    void setUp() {
        businessRepository = mock(BusinessRepository.class);
        userRepository = mock(UserRepository.class);
        passwordEncoder = new BCryptPasswordEncoder();
        jwtService = new JwtService(new JwtProperties(
                "test-secret-key-that-is-at-least-32-bytes-long",
                900_000L,
                1_209_600_000L
        ));
        authService = new AuthService(businessRepository, userRepository, passwordEncoder, jwtService);
    }

    @Test
    void registerCreatesBusinessAndNormalizedUserWithHashedPassword() {
        when(userRepository.existsByEmailIgnoreCase("alice@ecosteel.in")).thenReturn(false);
        when(businessRepository.save(any(Business.class))).thenAnswer(inv -> {
            Business b = inv.getArgument(0);
            b.setId(UUID.randomUUID());
            return b;
        });
        when(userRepository.save(any(User.class))).thenAnswer(inv -> {
            User u = inv.getArgument(0);
            u.setId(UUID.randomUUID());
            assertNotEquals("StrongPass123", u.getCredentialHash());
            assertTrue(passwordEncoder.matches("StrongPass123", u.getCredentialHash()));
            return u;
        });

        RegisterRequest request = new RegisterRequest(
                "Alice Sharma",
                "  Alice@EcoSteel.IN ",
                "StrongPass123",
                "EcoSteel Pvt Ltd",
                "Plot 12, MIDC",
                "Pune",
                "Maharashtra",
                "411001",
                null,
                null
        );

        UserResponse response = authService.register(request);

        assertNotNull(response.id());
        assertNotNull(response.businessId());
        assertEquals("alice@ecosteel.in", response.email());
        assertEquals("EcoSteel Pvt Ltd", response.businessName());
        assertEquals(UserRole.USER, response.role());
        assertEquals(UserStatus.ACTIVE, response.status());
    }

    @Test
    void registerRejectsDuplicateEmail() {
        when(userRepository.existsByEmailIgnoreCase("alice@ecosteel.in")).thenReturn(true);

        RegisterRequest request = new RegisterRequest(
                "Alice", "alice@ecosteel.in", "StrongPass123",
                "EcoSteel", "Plot 12", "Pune", "Maharashtra", "411001", null, null
        );

        assertThrows(ConflictException.class, () -> authService.register(request));
    }

    @Test
    void loginReturnsSessionForValidCredentials() {
        Business b = new Business();
        b.setId(UUID.randomUUID());
        b.setName("EcoSteel");

        User u = new User();
        u.setId(UUID.randomUUID());
        u.setBusiness(b);
        u.setName("Alice");
        u.setEmail("alice@ecosteel.in");
        u.setCredentialHash(passwordEncoder.encode("StrongPass123"));
        u.setRole(UserRole.USER);
        u.setStatus(UserStatus.ACTIVE);

        when(userRepository.findByEmailIgnoreCase("alice@ecosteel.in")).thenReturn(Optional.of(u));

        SessionResponse session = authService.login(new LoginRequest("ALICE@ecosteel.in", "StrongPass123"));

        assertEquals("Bearer", session.tokenType());
        assertNotNull(session.accessToken());
        assertEquals(u.getId(), session.user().id());
    }

    @Test
    void loginRejectsWrongPasswordAndDisabledAccount() {
        Business b = new Business();
        b.setId(UUID.randomUUID());
        b.setName("EcoSteel");

        User u = new User();
        u.setId(UUID.randomUUID());
        u.setBusiness(b);
        u.setEmail("alice@ecosteel.in");
        u.setCredentialHash(passwordEncoder.encode("StrongPass123"));
        u.setRole(UserRole.USER);
        u.setStatus(UserStatus.ACTIVE);

        when(userRepository.findByEmailIgnoreCase("alice@ecosteel.in")).thenReturn(Optional.of(u));

        assertThrows(
                UnauthorizedException.class,
                () -> authService.login(new LoginRequest("alice@ecosteel.in", "wrong-pass"))
        );

        u.setStatus(UserStatus.DISABLED);
        assertThrows(
                UnauthorizedException.class,
                () -> authService.login(new LoginRequest("alice@ecosteel.in", "StrongPass123"))
        );
    }
}
