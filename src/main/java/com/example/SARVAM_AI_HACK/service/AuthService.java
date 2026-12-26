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
import com.example.SARVAM_AI_HACK.security.JwtService;
import com.example.SARVAM_AI_HACK.validation.CoordinateValidator;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final BusinessRepository businessRepository;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    @Transactional
    public UserResponse register(RegisterRequest request) {
        CoordinateValidator.validatePair(request.latitude(), request.longitude());

        String normalizedEmail = normalizeEmail(request.email());
        if (userRepository.existsByEmailIgnoreCase(normalizedEmail)) {
            throw new ConflictException("An account with this email already exists.");
        }

        Business business = new Business();
        business.setName(request.businessName().trim());
        business.setAddress(request.address().trim());
        business.setCity(request.city().trim());
        business.setState(request.state().trim());
        business.setPostalCode(request.postalCode().trim());
        business.setLatitude(request.latitude());
        business.setLongitude(request.longitude());
        business = businessRepository.save(business);

        User user = new User();
        user.setBusiness(business);
        user.setName(request.name().trim());
        user.setEmail(normalizedEmail);
        user.setCredentialHash(passwordEncoder.encode(request.password()));
        user.setRole(UserRole.USER);
        user.setStatus(UserStatus.ACTIVE);
        user = userRepository.save(user);

        return UserResponse.from(user);
    }

    @Transactional(readOnly = true)
    public SessionResponse login(LoginRequest request) {
        String normalizedEmail = normalizeEmail(request.email());
        User user = userRepository.findByEmailIgnoreCase(normalizedEmail)
                .orElseThrow(() -> new UnauthorizedException("Invalid email or password."));

        if (!passwordEncoder.matches(request.password(), user.getCredentialHash())) {
            throw new UnauthorizedException("Invalid email or password.");
        }

        if (user.getStatus() != UserStatus.ACTIVE) {
            throw new UnauthorizedException("This account is disabled. Please contact support.");
        }

        String accessToken = jwtService.generateAccessToken(user);
        return new SessionResponse(
                accessToken,
                "Bearer",
                jwtService.getAccessTokenExpirationSeconds(),
                UserResponse.from(user)
        );
    }

    private String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }
}
