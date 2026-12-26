package com.example.SARVAM_AI_HACK.dto.ai;

import jakarta.validation.constraints.NotNull;

import java.util.UUID;

public record MatchExplanationRequest(
        @NotNull(message = "Requirement ID is required.")
        UUID requirementId,

        @NotNull(message = "Listing ID is required.")
        UUID listingId
) {
}
