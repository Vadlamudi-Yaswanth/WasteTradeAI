package com.example.SARVAM_AI_HACK.dto.ai;

import java.util.UUID;

public record ExplanationResponse(
        UUID requirementId,
        UUID listingId,
        int score,
        String explanation
) {
}
