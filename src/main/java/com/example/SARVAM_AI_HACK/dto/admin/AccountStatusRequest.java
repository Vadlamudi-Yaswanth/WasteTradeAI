package com.example.SARVAM_AI_HACK.dto.admin;

import com.example.SARVAM_AI_HACK.entity.UserStatus;
import jakarta.validation.constraints.NotNull;

public record AccountStatusRequest(
        @NotNull(message = "Account status is required.")
        UserStatus status
) {
}
