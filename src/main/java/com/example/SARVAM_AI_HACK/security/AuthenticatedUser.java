package com.example.SARVAM_AI_HACK.security;

import com.example.SARVAM_AI_HACK.entity.UserRole;

import java.util.UUID;

public record AuthenticatedUser(
        UUID id,
        UUID businessId,
        String email,
        UserRole role
) {
}
