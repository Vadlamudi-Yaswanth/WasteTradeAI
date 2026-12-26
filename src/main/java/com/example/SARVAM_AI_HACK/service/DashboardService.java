package com.example.SARVAM_AI_HACK.service;

import com.example.SARVAM_AI_HACK.dto.common.PageResponse;
import com.example.SARVAM_AI_HACK.dto.dashboard.DashboardResponse;
import com.example.SARVAM_AI_HACK.dto.dashboard.DashboardResponse.BuyerSummary;
import com.example.SARVAM_AI_HACK.dto.dashboard.DashboardResponse.SupplierSummary;
import com.example.SARVAM_AI_HACK.dto.dashboard.DashboardResponse.UnitQuantity;
import com.example.SARVAM_AI_HACK.dto.deal.DealResponse;
import com.example.SARVAM_AI_HACK.dto.marketplace.ListingSummary;
import com.example.SARVAM_AI_HACK.dto.match.MatchResponse;
import com.example.SARVAM_AI_HACK.dto.offer.OfferResponse;
import com.example.SARVAM_AI_HACK.dto.requirement.RequirementResponse;
import com.example.SARVAM_AI_HACK.entity.BuyerRequirement;
import com.example.SARVAM_AI_HACK.entity.Deal;
import com.example.SARVAM_AI_HACK.entity.DealStatus;
import com.example.SARVAM_AI_HACK.entity.ListingStatus;
import com.example.SARVAM_AI_HACK.entity.MaterialUnit;
import com.example.SARVAM_AI_HACK.entity.RequirementStatus;
import com.example.SARVAM_AI_HACK.entity.WasteListing;
import com.example.SARVAM_AI_HACK.repository.DealRepository;
import com.example.SARVAM_AI_HACK.repository.ListingRepository;
import com.example.SARVAM_AI_HACK.repository.OfferRepository;
import com.example.SARVAM_AI_HACK.repository.RequirementRepository;
import com.example.SARVAM_AI_HACK.security.AuthenticatedUser;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class DashboardService {

    private static final int RECENT_LIMIT = 5;

    private final ListingRepository listingRepository;
    private final RequirementRepository requirementRepository;
    private final OfferRepository offerRepository;
    private final DealRepository dealRepository;
    private final MatchingService matchingService;

    @Transactional(readOnly = true)
    public DashboardResponse getDashboard(AuthenticatedUser principal) {
        UUID businessId = principal.businessId();
        Pageable recentPage = PageRequest.of(0, RECENT_LIMIT, Sort.by(Sort.Order.desc("createdAt"), Sort.Order.asc("id")));
        Pageable recentUnorderedPage = PageRequest.of(0, RECENT_LIMIT);

        SupplierSummary supplier = buildSupplierSummary(businessId, recentPage, recentUnorderedPage);
        BuyerSummary buyer = buildBuyerSummary(principal, businessId, recentPage, recentUnorderedPage);

        return new DashboardResponse(supplier, buyer);
    }

    private SupplierSummary buildSupplierSummary(UUID businessId, Pageable recentPage, Pageable recentOfferDealPage) {
        long totalListings = listingRepository.countByBusinessId(businessId);
        long activeListings = listingRepository.countByBusinessIdAndStatus(businessId, ListingStatus.ACTIVE);

        List<WasteListing> activeListingRows = listingRepository.findByBusinessIdAndStatusIn(
                businessId,
                List.of(ListingStatus.ACTIVE)
        );
        Map<UUID, BigDecimal> activeReserved = loadReservedQuantities(activeListingRows);

        Map<MaterialUnit, BigDecimal> totalsByUnit = new EnumMap<>(MaterialUnit.class);
        for (WasteListing listing : activeListingRows) {
            BigDecimal reserved = activeReserved.getOrDefault(listing.getId(), BigDecimal.ZERO);
            BigDecimal available = listing.getRemainingQuantity()
                    .subtract(reserved)
                    .max(BigDecimal.ZERO);
            totalsByUnit.merge(listing.getUnit(), available, BigDecimal::add);
        }

        List<UnitQuantity> availableByUnit = new ArrayList<>();
        for (MaterialUnit unit : MaterialUnit.values()) {
            BigDecimal total = totalsByUnit.get(unit);
            if (total != null && total.compareTo(BigDecimal.ZERO) > 0) {
                availableByUnit.add(new UnitQuantity(unit, total.setScale(3, RoundingMode.HALF_UP).toPlainString()));
            }
        }

        long receivedPendingOffers = offerRepository.countReceivedPendingForSupplier(businessId);
        long confirmedDeals = dealRepository.countForSupplierByStatus(businessId, DealStatus.CONFIRMED);
        long completedDeals = dealRepository.countForSupplierByStatus(businessId, DealStatus.COMPLETED);

        List<WasteListing> recentListingRows = listingRepository.findByBusinessId(businessId, recentPage).getContent();
        Map<UUID, BigDecimal> recentReserved = loadReservedQuantities(recentListingRows);
        List<ListingSummary> recentListings = recentListingRows.stream()
                .map(l -> ListingSummary.from(l, recentReserved.getOrDefault(l.getId(), BigDecimal.ZERO)))
                .toList();

        List<OfferResponse> recentPendingOffers = offerRepository
                .findRecentReceivedPendingForSupplier(businessId, recentOfferDealPage)
                .stream()
                .map(o -> OfferResponse.from(o, null))
                .toList();

        List<Deal> recentDealRows = dealRepository.findRecentConfirmedForSupplier(businessId, recentOfferDealPage);
        Map<UUID, BigDecimal> dealListingReserved = loadReservedQuantitiesForDeals(recentDealRows);
        List<DealResponse> recentActiveDeals = recentDealRows.stream()
                .map(d -> DealResponse.from(
                        d,
                        dealListingReserved.getOrDefault(d.getOffer().getListing().getId(), BigDecimal.ZERO)
                ))
                .toList();

        return new SupplierSummary(
                totalListings,
                activeListings,
                availableByUnit,
                receivedPendingOffers,
                confirmedDeals,
                completedDeals,
                recentListings,
                recentPendingOffers,
                recentActiveDeals
        );
    }

    private BuyerSummary buildBuyerSummary(
            AuthenticatedUser principal,
            UUID businessId,
            Pageable recentPage,
            Pageable recentOfferDealPage
    ) {
        long activeRequirementsCount = requirementRepository.countByBusinessIdAndStatus(
                businessId,
                RequirementStatus.ACTIVE
        );

        List<BuyerRequirement> activeRequirements = requirementRepository.findByBusinessIdAndStatus(
                businessId,
                RequirementStatus.ACTIVE
        );
        Set<UUID> distinctListingIds = new HashSet<>();
        for (BuyerRequirement requirement : activeRequirements) {
            PageResponse<MatchResponse> matches = matchingService.findMatches(
                    requirement.getId(),
                    principal,
                    0,
                    MatchingService.MAX_PAGE_SIZE
            );
            for (MatchResponse match : matches.items()) {
                distinctListingIds.add(match.listing().id());
            }
        }

        long receivedPendingOffers = offerRepository.countReceivedPendingForBuyer(businessId);
        long confirmedDeals = dealRepository.countForBuyerByStatus(businessId, DealStatus.CONFIRMED);
        long completedDeals = dealRepository.countForBuyerByStatus(businessId, DealStatus.COMPLETED);

        List<RequirementResponse> recentRequirements = requirementRepository
                .findByBusinessId(businessId, recentPage)
                .getContent()
                .stream()
                .map(RequirementResponse::from)
                .toList();

        List<OfferResponse> recentPendingOffers = offerRepository
                .findRecentReceivedPendingForBuyer(businessId, recentOfferDealPage)
                .stream()
                .map(o -> OfferResponse.from(o, null))
                .toList();

        List<Deal> recentDealRows = dealRepository.findRecentConfirmedForBuyer(businessId, recentOfferDealPage);
        Map<UUID, BigDecimal> dealListingReserved = loadReservedQuantitiesForDeals(recentDealRows);
        List<DealResponse> recentActiveDeals = recentDealRows.stream()
                .map(d -> DealResponse.from(
                        d,
                        dealListingReserved.getOrDefault(d.getOffer().getListing().getId(), BigDecimal.ZERO)
                ))
                .toList();

        return new BuyerSummary(
                activeRequirementsCount,
                distinctListingIds.size(),
                receivedPendingOffers,
                confirmedDeals,
                completedDeals,
                recentRequirements,
                recentPendingOffers,
                recentActiveDeals
        );
    }

    private Map<UUID, BigDecimal> loadReservedQuantities(List<WasteListing> listings) {
        if (listings.isEmpty()) {
            return Map.of();
        }
        List<UUID> ids = listings.stream().map(WasteListing::getId).distinct().toList();
        return queryReservations(ids);
    }

    private Map<UUID, BigDecimal> loadReservedQuantitiesForDeals(List<Deal> deals) {
        if (deals.isEmpty()) {
            return Map.of();
        }
        List<UUID> ids = deals.stream().map(d -> d.getOffer().getListing().getId()).distinct().toList();
        return queryReservations(ids);
    }

    private Map<UUID, BigDecimal> queryReservations(List<UUID> listingIds) {
        List<DealRepository.ListingReservation> rows = dealRepository.sumConfirmedQuantitiesByListingIds(listingIds);
        Map<UUID, BigDecimal> map = new HashMap<>(rows.size());
        for (DealRepository.ListingReservation row : rows) {
            map.put(row.getListingId(), row.getReservedQuantity());
        }
        return map;
    }
}
