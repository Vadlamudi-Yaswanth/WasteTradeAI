package com.example.SARVAM_AI_HACK.service;

import com.example.SARVAM_AI_HACK.dto.common.PageResponse;
import com.example.SARVAM_AI_HACK.dto.dashboard.DashboardResponse;
import com.example.SARVAM_AI_HACK.dto.marketplace.ListingSummary;
import com.example.SARVAM_AI_HACK.dto.match.MatchResponse;
import com.example.SARVAM_AI_HACK.entity.Business;
import com.example.SARVAM_AI_HACK.entity.BuyerRequirement;
import com.example.SARVAM_AI_HACK.entity.DealStatus;
import com.example.SARVAM_AI_HACK.entity.ListingStatus;
import com.example.SARVAM_AI_HACK.entity.MaterialCategory;
import com.example.SARVAM_AI_HACK.entity.MaterialUnit;
import com.example.SARVAM_AI_HACK.entity.QualityGrade;
import com.example.SARVAM_AI_HACK.entity.RequirementStatus;
import com.example.SARVAM_AI_HACK.entity.UserRole;
import com.example.SARVAM_AI_HACK.entity.WasteListing;
import com.example.SARVAM_AI_HACK.repository.DealRepository;
import com.example.SARVAM_AI_HACK.repository.ListingRepository;
import com.example.SARVAM_AI_HACK.repository.OfferRepository;
import com.example.SARVAM_AI_HACK.repository.RequirementRepository;
import com.example.SARVAM_AI_HACK.security.AuthenticatedUser;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class DashboardServiceTest {

    private ListingRepository listingRepository;
    private RequirementRepository requirementRepository;
    private OfferRepository offerRepository;
    private DealRepository dealRepository;
    private MatchingService matchingService;
    private DashboardService dashboardService;

    private AuthenticatedUser principal;
    private Business business;

    @BeforeEach
    void setUp() {
        listingRepository = mock(ListingRepository.class);
        requirementRepository = mock(RequirementRepository.class);
        offerRepository = mock(OfferRepository.class);
        dealRepository = mock(DealRepository.class);
        matchingService = mock(MatchingService.class);
        dashboardService = new DashboardService(
                listingRepository, requirementRepository, offerRepository, dealRepository, matchingService
        );

        business = new Business();
        business.setId(UUID.randomUUID());
        business.setName("TestCorp");
        principal = new AuthenticatedUser(UUID.randomUUID(), business.getId(), "u@test.in", UserRole.USER);
    }

    @Test
    void returnsZeroCountsForEmptyBusiness() {
        when(listingRepository.countByBusinessId(business.getId())).thenReturn(0L);
        when(listingRepository.countByBusinessIdAndStatus(business.getId(), ListingStatus.ACTIVE)).thenReturn(0L);
        when(listingRepository.findByBusinessIdAndStatusIn(eq(business.getId()), any())).thenReturn(List.of());
        when(listingRepository.findByBusinessId(eq(business.getId()), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of()));
        when(offerRepository.countReceivedPendingForSupplier(business.getId())).thenReturn(0L);
        when(offerRepository.findRecentReceivedPendingForSupplier(eq(business.getId()), any(Pageable.class)))
                .thenReturn(List.of());
        when(dealRepository.countForSupplierByStatus(eq(business.getId()), any(DealStatus.class))).thenReturn(0L);
        when(dealRepository.findRecentConfirmedForSupplier(eq(business.getId()), any(Pageable.class)))
                .thenReturn(List.of());

        when(requirementRepository.countByBusinessIdAndStatus(business.getId(), RequirementStatus.ACTIVE)).thenReturn(0L);
        when(requirementRepository.findByBusinessIdAndStatus(business.getId(), RequirementStatus.ACTIVE)).thenReturn(List.of());
        when(requirementRepository.findByBusinessId(eq(business.getId()), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of()));
        when(offerRepository.countReceivedPendingForBuyer(business.getId())).thenReturn(0L);
        when(offerRepository.findRecentReceivedPendingForBuyer(eq(business.getId()), any(Pageable.class)))
                .thenReturn(List.of());
        when(dealRepository.countForBuyerByStatus(eq(business.getId()), any(DealStatus.class))).thenReturn(0L);
        when(dealRepository.findRecentConfirmedForBuyer(eq(business.getId()), any(Pageable.class)))
                .thenReturn(List.of());

        DashboardResponse response = dashboardService.getDashboard(principal);

        assertEquals(0L, response.supplier().totalListings());
        assertEquals(0L, response.supplier().activeListings());
        assertTrue(response.supplier().availableQuantityByUnit().isEmpty());
        assertEquals(0L, response.buyer().activeRequirements());
        assertEquals(0L, response.buyer().distinctEligibleMatches());
    }

    @Test
    void groupsAvailableStockByUnitAndCountsDistinctMatches() {
        WasteListing kgListing = makeListing(MaterialUnit.KG, "1000.000");
        WasteListing tonneListing = makeListing(MaterialUnit.TONNE, "5.500");

        when(listingRepository.countByBusinessId(business.getId())).thenReturn(3L);
        when(listingRepository.countByBusinessIdAndStatus(business.getId(), ListingStatus.ACTIVE)).thenReturn(2L);
        when(listingRepository.findByBusinessIdAndStatusIn(eq(business.getId()), any()))
                .thenReturn(List.of(kgListing, tonneListing));
        when(dealRepository.sumConfirmedQuantitiesByListingIds(any())).thenReturn(List.of(
                new DealRepository.ListingReservation() {
                    @Override
                    public UUID getListingId() {
                        return kgListing.getId();
                    }

                    @Override
                    public BigDecimal getReservedQuantity() {
                        return new BigDecimal("250.000");
                    }
                }
        ));
        when(listingRepository.findByBusinessId(eq(business.getId()), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(kgListing, tonneListing)));
        when(offerRepository.countReceivedPendingForSupplier(business.getId())).thenReturn(2L);
        when(offerRepository.findRecentReceivedPendingForSupplier(eq(business.getId()), any(Pageable.class)))
                .thenReturn(List.of());
        when(dealRepository.countForSupplierByStatus(business.getId(), DealStatus.CONFIRMED)).thenReturn(1L);
        when(dealRepository.countForSupplierByStatus(business.getId(), DealStatus.COMPLETED)).thenReturn(4L);
        when(dealRepository.findRecentConfirmedForSupplier(eq(business.getId()), any(Pageable.class)))
                .thenReturn(List.of());

        // Two active requirements matching the same listing ID => distinct count = 1
        BuyerRequirement r1 = new BuyerRequirement();
        r1.setId(UUID.randomUUID());
        BuyerRequirement r2 = new BuyerRequirement();
        r2.setId(UUID.randomUUID());
        UUID sharedListingId = UUID.randomUUID();
        ListingSummary sharedSummary = new ListingSummary(
                sharedListingId, UUID.randomUUID(), "OtherCo", MaterialCategory.METAL,
                "Aluminium", MaterialUnit.KG, "500.000", "180.00", QualityGrade.A,
                "Pune", false, null, Instant.now(), Instant.now()
        );
        MatchResponse sharedMatch = new MatchResponse(sharedSummary, 95, null, false, List.of());

        when(requirementRepository.countByBusinessIdAndStatus(business.getId(), RequirementStatus.ACTIVE)).thenReturn(2L);
        when(requirementRepository.findByBusinessIdAndStatus(business.getId(), RequirementStatus.ACTIVE))
                .thenReturn(List.of(r1, r2));
        when(matchingService.findMatches(eq(r1.getId()), eq(principal), eq(0), eq(MatchingService.MAX_PAGE_SIZE)))
                .thenReturn(new PageResponse<>(List.of(sharedMatch), 0, 50, 1));
        when(matchingService.findMatches(eq(r2.getId()), eq(principal), eq(0), eq(MatchingService.MAX_PAGE_SIZE)))
                .thenReturn(new PageResponse<>(List.of(sharedMatch), 0, 50, 1));
        when(requirementRepository.findByBusinessId(eq(business.getId()), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of()));
        when(offerRepository.countReceivedPendingForBuyer(business.getId())).thenReturn(1L);
        when(offerRepository.findRecentReceivedPendingForBuyer(eq(business.getId()), any(Pageable.class)))
                .thenReturn(List.of());
        when(dealRepository.countForBuyerByStatus(business.getId(), DealStatus.CONFIRMED)).thenReturn(1L);
        when(dealRepository.countForBuyerByStatus(business.getId(), DealStatus.COMPLETED)).thenReturn(2L);
        when(dealRepository.findRecentConfirmedForBuyer(eq(business.getId()), any(Pageable.class)))
                .thenReturn(List.of());

        DashboardResponse response = dashboardService.getDashboard(principal);

        assertEquals(2, response.supplier().availableQuantityByUnit().size());
        assertEquals(MaterialUnit.KG, response.supplier().availableQuantityByUnit().get(0).unit());
        assertEquals("750.000", response.supplier().availableQuantityByUnit().get(0).availableQuantity());
        assertEquals(MaterialUnit.TONNE, response.supplier().availableQuantityByUnit().get(1).unit());
        assertEquals("5.500", response.supplier().availableQuantityByUnit().get(1).availableQuantity());
        assertEquals(1L, response.buyer().distinctEligibleMatches());
        assertEquals(2L, response.buyer().activeRequirements());
    }

    private WasteListing makeListing(MaterialUnit unit, String remaining) {
        WasteListing l = new WasteListing();
        l.setId(UUID.randomUUID());
        l.setBusiness(business);
        l.setCategory(MaterialCategory.METAL);
        l.setMaterial("Aluminium");
        l.setUnit(unit);
        l.setRemainingQuantity(new BigDecimal(remaining));
        l.setPricePerUnit(new BigDecimal("180.00"));
        l.setQuality(QualityGrade.A);
        l.setLocation("Pune");
        l.setStatus(ListingStatus.ACTIVE);
        l.setCreatedAt(Instant.now());
        l.setUpdatedAt(Instant.now());
        return l;
    }
}
