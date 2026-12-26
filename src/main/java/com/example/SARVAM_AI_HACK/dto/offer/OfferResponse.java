package com.example.SARVAM_AI_HACK.dto.offer;

import com.example.SARVAM_AI_HACK.entity.ListingStatus;
import com.example.SARVAM_AI_HACK.entity.MaterialCategory;
import com.example.SARVAM_AI_HACK.entity.MaterialUnit;
import com.example.SARVAM_AI_HACK.entity.Offer;
import com.example.SARVAM_AI_HACK.entity.OfferStatus;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.UUID;

public record OfferResponse(
        UUID id,
        UUID listingId,
        String listingMaterial,
        MaterialCategory listingCategory,
        MaterialUnit listingUnit,
        ListingStatus listingStatus,
        UUID supplierBusinessId,
        String supplierBusinessName,
        UUID buyerBusinessId,
        String buyerBusinessName,
        UUID requirementId,
        UUID previousOfferId,
        UUID createdById,
        String createdByName,
        UUID createdByBusinessId,
        String createdByBusinessName,
        String quantity,
        String pricePerUnit,
        String totalValue,
        OfferStatus status,
        UUID dealId,
        Instant createdAt
) {
    public static OfferResponse from(Offer offer, UUID dealId) {
        BigDecimal qty = offer.getQuantity().setScale(3, RoundingMode.HALF_UP);
        BigDecimal price = offer.getPricePerUnit().setScale(2, RoundingMode.HALF_UP);
        BigDecimal total = qty.multiply(price).setScale(2, RoundingMode.HALF_UP);

        return new OfferResponse(
                offer.getId(),
                offer.getListing().getId(),
                offer.getListing().getMaterial(),
                offer.getListing().getCategory(),
                offer.getListing().getUnit(),
                offer.getListing().getStatus(),
                offer.getListing().getBusiness().getId(),
                offer.getListing().getBusiness().getName(),
                offer.getBuyerBusiness().getId(),
                offer.getBuyerBusiness().getName(),
                offer.getRequirement() == null ? null : offer.getRequirement().getId(),
                offer.getPreviousOffer() == null ? null : offer.getPreviousOffer().getId(),
                offer.getCreatedBy().getId(),
                offer.getCreatedBy().getName(),
                offer.getCreatedBy().getBusiness().getId(),
                offer.getCreatedBy().getBusiness().getName(),
                qty.toPlainString(),
                price.toPlainString(),
                total.toPlainString(),
                offer.getStatus(),
                dealId,
                offer.getCreatedAt()
        );
    }
}
