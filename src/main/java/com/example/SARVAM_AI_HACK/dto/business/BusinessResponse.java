package com.example.SARVAM_AI_HACK.dto.business;

import com.example.SARVAM_AI_HACK.entity.Business;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record BusinessResponse(
        UUID id,
        String name,
        String address,
        String city,
        String state,
        String postalCode,
        String latitude,
        String longitude,
        Instant createdAt,
        Instant updatedAt
) {
    public static BusinessResponse from(Business business) {
        return new BusinessResponse(
                business.getId(),
                business.getName(),
                business.getAddress(),
                business.getCity(),
                business.getState(),
                business.getPostalCode(),
                toPlainOrNull(business.getLatitude()),
                toPlainOrNull(business.getLongitude()),
                business.getCreatedAt(),
                business.getUpdatedAt()
        );
    }

    private static String toPlainOrNull(BigDecimal value) {
        return value == null ? null : value.toPlainString();
    }
}
