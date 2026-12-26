package com.example.SARVAM_AI_HACK.dto.offer;

import com.example.SARVAM_AI_HACK.entity.ListingStatus;
import com.example.SARVAM_AI_HACK.entity.MaterialUnit;

import java.util.List;
import java.util.UUID;

public record OfferHistoryResponse(
        UUID currentOfferId,
        UUID listingId,
        String listingMaterial,
        MaterialUnit listingUnit,
        ListingStatus listingStatus,
        UUID supplierBusinessId,
        String supplierBusinessName,
        UUID buyerBusinessId,
        String buyerBusinessName,
        UUID requirementId,
        List<OfferResponse> revisions
) {
}
