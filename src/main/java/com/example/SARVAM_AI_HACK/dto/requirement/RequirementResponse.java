package com.example.SARVAM_AI_HACK.dto.requirement;

import com.example.SARVAM_AI_HACK.entity.BuyerRequirement;
import com.example.SARVAM_AI_HACK.entity.MaterialCategory;
import com.example.SARVAM_AI_HACK.entity.MaterialUnit;
import com.example.SARVAM_AI_HACK.entity.QualityGrade;
import com.example.SARVAM_AI_HACK.entity.RequirementStatus;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.UUID;

public record RequirementResponse(
        UUID id,
        UUID businessId,
        String businessName,
        UUID createdBy,
        MaterialCategory category,
        String material,
        MaterialUnit unit,
        String quantity,
        QualityGrade minimumQuality,
        String minPrice,
        String maxPrice,
        String location,
        String latitude,
        String longitude,
        String description,
        RequirementStatus status,
        Instant createdAt,
        Instant updatedAt
) {
    public static RequirementResponse from(BuyerRequirement r) {
        return new RequirementResponse(
                r.getId(),
                r.getBusiness().getId(),
                r.getBusiness().getName(),
                r.getCreatedBy().getId(),
                r.getCategory(),
                r.getMaterial(),
                r.getUnit(),
                r.getQuantity().setScale(3, RoundingMode.HALF_UP).toPlainString(),
                r.getMinimumQuality(),
                r.getMinPrice().setScale(2, RoundingMode.HALF_UP).toPlainString(),
                r.getMaxPrice().setScale(2, RoundingMode.HALF_UP).toPlainString(),
                r.getLocation(),
                toPlainOrNull(r.getLatitude()),
                toPlainOrNull(r.getLongitude()),
                r.getDescription(),
                r.getStatus(),
                r.getCreatedAt(),
                r.getUpdatedAt()
        );
    }

    private static String toPlainOrNull(BigDecimal value) {
        return value == null ? null : value.toPlainString();
    }
}
