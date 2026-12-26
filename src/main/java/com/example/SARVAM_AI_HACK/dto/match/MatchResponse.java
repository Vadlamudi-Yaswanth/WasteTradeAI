package com.example.SARVAM_AI_HACK.dto.match;

import com.example.SARVAM_AI_HACK.dto.marketplace.ListingSummary;

import java.util.List;

public record MatchResponse(
        ListingSummary listing,
        int score,
        String distanceKm,
        boolean distanceKnown,
        List<ScoreFactor> factors
) {
    public record ScoreFactor(
            String key,
            String label,
            int points,
            int maxPoints,
            boolean included,
            String detail
    ) {
    }
}
