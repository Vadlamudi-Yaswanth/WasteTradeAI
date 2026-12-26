package com.example.SARVAM_AI_HACK.dto.auth;

import com.example.SARVAM_AI_HACK.dto.user.UserResponse;

public record SessionResponse(
        String accessToken,
        String tokenType,
        long expiresIn,
        UserResponse user
) {
}
