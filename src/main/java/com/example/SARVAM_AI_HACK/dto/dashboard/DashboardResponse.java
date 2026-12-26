package com.example.SARVAM_AI_HACK.dto.dashboard;

import com.example.SARVAM_AI_HACK.dto.deal.DealResponse;
import com.example.SARVAM_AI_HACK.dto.marketplace.ListingSummary;
import com.example.SARVAM_AI_HACK.dto.offer.OfferResponse;
import com.example.SARVAM_AI_HACK.dto.requirement.RequirementResponse;
import com.example.SARVAM_AI_HACK.entity.MaterialUnit;

import java.util.List;

public record DashboardResponse(
        SupplierSummary supplier,
        BuyerSummary buyer
) {
    public record UnitQuantity(
            MaterialUnit unit,
            String availableQuantity
    ) {
    }

    public record SupplierSummary(
            long totalListings,
            long activeListings,
            List<UnitQuantity> availableQuantityByUnit,
            long receivedPendingOffers,
            long confirmedDeals,
            long completedDeals,
            List<ListingSummary> recentListings,
            List<OfferResponse> recentPendingOffers,
            List<DealResponse> recentActiveDeals
    ) {
    }

    public record BuyerSummary(
            long activeRequirements,
            long distinctEligibleMatches,
            long receivedPendingOffers,
            long confirmedDeals,
            long completedDeals,
            List<RequirementResponse> recentRequirements,
            List<OfferResponse> recentPendingOffers,
            List<DealResponse> recentActiveDeals
    ) {
    }
}
