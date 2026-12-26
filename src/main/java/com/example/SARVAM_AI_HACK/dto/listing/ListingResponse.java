package com.example.SARVAM_AI_HACK.dto.listing;

import com.example.SARVAM_AI_HACK.entity.ListingStatus;
import com.example.SARVAM_AI_HACK.entity.MaterialCategory;
import com.example.SARVAM_AI_HACK.entity.MaterialUnit;
import com.example.SARVAM_AI_HACK.entity.QualityGrade;
import com.example.SARVAM_AI_HACK.entity.WasteListing;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.UUID;

public record ListingResponse(
        UUID id,
        UUID businessId,
        String businessName,
        UUID createdBy,
        MaterialCategory category,
        String material,
        MaterialUnit unit,
        String remainingQuantity,
        String reservedQuantity,
        String availableQuantity,
        String pricePerUnit,
        QualityGrade quality,
        String description,
        String location,
        String latitude,
        String longitude,
        boolean hasImage,
        String imageUrl,
        ListingStatus status,
        Instant createdAt,
        Instant updatedAt
) {
    public static ListingResponse from(WasteListing listing, BigDecimal reservedQuantity) {
        BigDecimal remaining = listing.getRemainingQuantity().setScale(3, RoundingMode.HALF_UP);
        BigDecimal reserved = (reservedQuantity == null ? BigDecimal.ZERO : reservedQuantity)
                .setScale(3, RoundingMode.HALF_UP);
        BigDecimal available = remaining.subtract(reserved).max(BigDecimal.ZERO).setScale(3, RoundingMode.HALF_UP);
        boolean hasImage = listing.getImageKey() != null && !listing.getImageKey().isBlank();

        return new ListingResponse(
                listing.getId(),
                listing.getBusiness().getId(),
                listing.getBusiness().getName(),
                listing.getCreatedBy().getId(),
                listing.getCategory(),
                listing.getMaterial(),
                listing.getUnit(),
                remaining.toPlainString(),
                reserved.toPlainString(),
                available.toPlainString(),
                listing.getPricePerUnit().setScale(2, RoundingMode.HALF_UP).toPlainString(),
                listing.getQuality(),
                listing.getDescription(),
                listing.getLocation(),
                toPlainOrNull(listing.getLatitude()),
                toPlainOrNull(listing.getLongitude()),
                hasImage,
                hasImage ? "/api/v1/listings/" + listing.getId() + "/image" : null,
                listing.getStatus(),
                listing.getCreatedAt(),
                listing.getUpdatedAt()
        );
    }

    private static String toPlainOrNull(BigDecimal value) {
        return value == null ? null : value.toPlainString();
    }
}
