package com.example.SARVAM_AI_HACK.dto.listing;

import java.util.UUID;

public record ImageResponse(
        UUID listingId,
        String imageUrl,
        String contentType,
        long sizeBytes
) {
}
