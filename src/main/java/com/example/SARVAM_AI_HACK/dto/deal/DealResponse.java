package com.example.SARVAM_AI_HACK.dto.deal;

import com.example.SARVAM_AI_HACK.entity.Deal;
import com.example.SARVAM_AI_HACK.entity.DealStatus;
import com.example.SARVAM_AI_HACK.entity.ListingStatus;
import com.example.SARVAM_AI_HACK.entity.MaterialCategory;
import com.example.SARVAM_AI_HACK.entity.MaterialUnit;
import com.example.SARVAM_AI_HACK.entity.Offer;
import com.example.SARVAM_AI_HACK.entity.WasteListing;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.UUID;

public record DealResponse(
        UUID id,
        UUID offerId,
        UUID listingId,
        String listingMaterial,
        MaterialCategory listingCategory,
        MaterialUnit listingUnit,
        ListingStatus listingStatus,
        UUID supplierBusinessId,
        String supplierBusinessName,
        UUID buyerBusinessId,
        String buyerBusinessName,
        String quantity,
        String pricePerUnit,
        String totalValue,
        String remainingQuantity,
        String reservedQuantity,
        String availableQuantity,
        DealStatus status,
        Instant createdAt,
        Instant updatedAt
) {
    public static DealResponse from(Deal deal, BigDecimal reservedQuantity) {
        Offer offer = deal.getOffer();
        WasteListing listing = offer.getListing();

        BigDecimal qty = offer.getQuantity().setScale(3, RoundingMode.HALF_UP);
        BigDecimal price = offer.getPricePerUnit().setScale(2, RoundingMode.HALF_UP);
        BigDecimal total = qty.multiply(price).setScale(2, RoundingMode.HALF_UP);

        BigDecimal remaining = listing.getRemainingQuantity().setScale(3, RoundingMode.HALF_UP);
        BigDecimal reserved = (reservedQuantity == null ? BigDecimal.ZERO : reservedQuantity)
                .setScale(3, RoundingMode.HALF_UP);
        BigDecimal available = remaining.subtract(reserved)
                .max(BigDecimal.ZERO)
                .setScale(3, RoundingMode.HALF_UP);

        return new DealResponse(
                deal.getId(),
                offer.getId(),
                listing.getId(),
                listing.getMaterial(),
                listing.getCategory(),
                listing.getUnit(),
                listing.getStatus(),
                listing.getBusiness().getId(),
                listing.getBusiness().getName(),
                offer.getBuyerBusiness().getId(),
                offer.getBuyerBusiness().getName(),
                qty.toPlainString(),
                price.toPlainString(),
                total.toPlainString(),
                remaining.toPlainString(),
                reserved.toPlainString(),
                available.toPlainString(),
                deal.getStatus(),
                deal.getCreatedAt(),
                deal.getUpdatedAt()
        );
    }
}
