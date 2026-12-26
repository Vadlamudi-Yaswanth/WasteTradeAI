package com.example.SARVAM_AI_HACK.dto.marketplace;

import com.example.SARVAM_AI_HACK.entity.MaterialCategory;
import com.example.SARVAM_AI_HACK.entity.MaterialUnit;
import com.example.SARVAM_AI_HACK.entity.QualityGrade;
import com.example.SARVAM_AI_HACK.entity.WasteListing;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.UUID;

public record ListingSummary(
        UUID id,
        UUID businessId,
        String businessName,
        MaterialCategory category,
        String material,
        MaterialUnit unit,
        String availableQuantity,
        String pricePerUnit,
        QualityGrade quality,
        String location,
        boolean hasImage,
        String imageUrl,
        Instant createdAt,
        Instant updatedAt
) {
    public static ListingSummary from(WasteListing listing, BigDecimal reservedQuantity) {
        BigDecimal remaining = listing.getRemainingQuantity().setScale(3, RoundingMode.HALF_UP);
        BigDecimal reserved = (reservedQuantity == null ? BigDecimal.ZERO : reservedQuantity)
                .setScale(3, RoundingMode.HALF_UP);
        BigDecimal available = remaining.subtract(reserved)
                .max(BigDecimal.ZERO)
                .setScale(3, RoundingMode.HALF_UP);
        boolean hasImage = listing.getImageKey() != null && !listing.getImageKey().isBlank();

        return new ListingSummary(
                listing.getId(),
                listing.getBusiness().getId(),
                listing.getBusiness().getName(),
                listing.getCategory(),
                listing.getMaterial(),
                listing.getUnit(),
                available.toPlainString(),
                listing.getPricePerUnit().setScale(2, RoundingMode.HALF_UP).toPlainString(),
                listing.getQuality(),
                listing.getLocation(),
                hasImage,
                hasImage ? "/api/v1/listings/" + listing.getId() + "/image" : null,
                listing.getCreatedAt(),
                listing.getUpdatedAt()
        );
    }
}
