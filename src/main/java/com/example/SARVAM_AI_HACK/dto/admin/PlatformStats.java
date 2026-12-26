package com.example.SARVAM_AI_HACK.dto.admin;

public record PlatformStats(
        long totalBusinesses,
        long totalUsers,
        long activeUsers,
        long disabledUsers,
        long totalListings,
        long activeListings,
        long removedListings,
        long activeRequirements,
        long confirmedDeals,
        long completedDeals
) {
}
