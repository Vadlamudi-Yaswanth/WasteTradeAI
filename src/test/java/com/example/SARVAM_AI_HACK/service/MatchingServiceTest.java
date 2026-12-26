package com.example.SARVAM_AI_HACK.service;

import com.example.SARVAM_AI_HACK.dto.common.PageResponse;
import com.example.SARVAM_AI_HACK.dto.match.MatchResponse;
import com.example.SARVAM_AI_HACK.entity.Business;
import com.example.SARVAM_AI_HACK.entity.BuyerRequirement;
import com.example.SARVAM_AI_HACK.entity.ListingStatus;
import com.example.SARVAM_AI_HACK.entity.MaterialCategory;
import com.example.SARVAM_AI_HACK.entity.MaterialUnit;
import com.example.SARVAM_AI_HACK.entity.QualityGrade;
import com.example.SARVAM_AI_HACK.entity.UserRole;
import com.example.SARVAM_AI_HACK.entity.WasteListing;
import com.example.SARVAM_AI_HACK.exception.ForbiddenException;
import com.example.SARVAM_AI_HACK.repository.DealRepository;
import com.example.SARVAM_AI_HACK.repository.ListingRepository;
import com.example.SARVAM_AI_HACK.repository.RequirementRepository;
import com.example.SARVAM_AI_HACK.security.AuthenticatedUser;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class MatchingServiceTest {

    private RequirementRepository requirementRepository;
    private ListingRepository listingRepository;
    private DealRepository dealRepository;
    private MatchingService matchingService;

    private Business buyerBusiness;
    private AuthenticatedUser buyerPrincipal;
    private BuyerRequirement requirement;

    @BeforeEach
    void setUp() {
        requirementRepository = mock(RequirementRepository.class);
        listingRepository = mock(ListingRepository.class);
        dealRepository = mock(DealRepository.class);
        matchingService = new MatchingService(requirementRepository, listingRepository, dealRepository);

        buyerBusiness = new Business();
        buyerBusiness.setId(UUID.randomUUID());
        buyerBusiness.setName("BuyerCo");

        buyerPrincipal = new AuthenticatedUser(UUID.randomUUID(), buyerBusiness.getId(), "buyer@co.in", UserRole.USER);

        requirement = new BuyerRequirement();
        requirement.setId(UUID.randomUUID());
        requirement.setBusiness(buyerBusiness);
        requirement.setCategory(MaterialCategory.METAL);
        requirement.setMaterial("Aluminium Scrap");
        requirement.setUnit(MaterialUnit.KG);
        requirement.setQuantity(new BigDecimal("500.000"));
        requirement.setMinimumQuality(QualityGrade.B);
        requirement.setMinPrice(new BigDecimal("150.00"));
        requirement.setMaxPrice(new BigDecimal("200.00"));
    }

    private WasteListing makeListing(
            UUID id,
            String material,
            MaterialUnit unit,
            String qty,
            String price,
            QualityGrade quality,
            BigDecimal lat,
            BigDecimal lon
    ) {
        Business supplier = new Business();
        supplier.setId(UUID.randomUUID());
        supplier.setName("Supplier " + id.toString().substring(0, 4));

        WasteListing l = new WasteListing();
        l.setId(id);
        l.setBusiness(supplier);
        l.setCategory(MaterialCategory.METAL);
        l.setMaterial(material);
        l.setUnit(unit);
        l.setRemainingQuantity(new BigDecimal(qty));
        l.setPricePerUnit(new BigDecimal(price));
        l.setQuality(quality);
        l.setLocation("Pune");
        l.setLatitude(lat);
        l.setLongitude(lon);
        l.setStatus(ListingStatus.ACTIVE);
        l.setCreatedAt(Instant.now());
        l.setUpdatedAt(Instant.now());
        return l;
    }

    @Test
    void enforcesRequirementOwnership() {
        when(requirementRepository.findWithBusinessById(requirement.getId()))
                .thenReturn(Optional.of(requirement));

        AuthenticatedUser other = new AuthenticatedUser(UUID.randomUUID(), UUID.randomUUID(), "x@y.in", UserRole.USER);
        assertThrows(ForbiddenException.class, () -> matchingService.findMatches(requirement.getId(), other, 0, 12));
    }

    @Test
    void excludesIncompatibleMaterialsUnitsQualityAndInsufficientStock() {
        when(requirementRepository.findWithBusinessById(requirement.getId()))
                .thenReturn(Optional.of(requirement));

        WasteListing good = makeListing(UUID.randomUUID(), "  aluminium   scrap ", MaterialUnit.KG, "600", "180.00", QualityGrade.A, null, null);
        WasteListing wrongMaterial = makeListing(UUID.randomUUID(), "Copper Scrap", MaterialUnit.KG, "600", "180.00", QualityGrade.A, null, null);
        WasteListing wrongUnit = makeListing(UUID.randomUUID(), "Aluminium Scrap", MaterialUnit.PIECE, "600", "180.00", QualityGrade.A, null, null);
        WasteListing lowQuality = makeListing(UUID.randomUUID(), "Aluminium Scrap", MaterialUnit.KG, "600", "180.00", QualityGrade.C, null, null);
        WasteListing lowStock = makeListing(UUID.randomUUID(), "Aluminium Scrap", MaterialUnit.KG, "400", "180.00", QualityGrade.A, null, null);
        WasteListing reservedOut = makeListing(UUID.randomUUID(), "Aluminium Scrap", MaterialUnit.KG, "600", "180.00", QualityGrade.A, null, null);

        when(listingRepository.findByStatusAndCategoryAndBusinessIdNot(
                ListingStatus.ACTIVE, MaterialCategory.METAL, buyerBusiness.getId()
        )).thenReturn(List.of(good, wrongMaterial, wrongUnit, lowQuality, lowStock, reservedOut));

        when(dealRepository.sumConfirmedQuantitiesByListingIds(any())).thenReturn(List.of(
                new DealRepository.ListingReservation() {
                    @Override
                    public UUID getListingId() {
                        return reservedOut.getId();
                    }

                    @Override
                    public BigDecimal getReservedQuantity() {
                        return new BigDecimal("200.000");
                    }
                }
        ));

        PageResponse<MatchResponse> result = matchingService.findMatches(requirement.getId(), buyerPrincipal, 0, 12);
        assertEquals(1, result.totalElements());
        assertEquals(good.getId(), result.items().get(0).listing().id());
        // Unknown distance: raw = 30+15+20+15+15 = 95, denominator = 95 => normalized 100
        assertEquals(100, result.items().get(0).score());
        assertFalse(result.items().get(0).distanceKnown());
        assertNull(result.items().get(0).distanceKm());
    }

    @Test
    void scoresQualityPriceDistanceAndBreaksTiesDeterministically() {
        requirement.setLatitude(new BigDecimal("18.520430"));
        requirement.setLongitude(new BigDecimal("73.856743"));
        when(requirementRepository.findWithBusinessById(requirement.getId()))
                .thenReturn(Optional.of(requirement));

        UUID idLow = UUID.fromString("00000000-0000-0000-0000-000000000001");
        UUID idHigh = UUID.fromString("00000000-0000-0000-0000-000000000002");

        // Near (same city, ~10km), Grade A (15), inside range (15) => 100
        WasteListing perfectCheap = makeListing(idLow, "Aluminium Scrap", MaterialUnit.KG, "1000", "160.00", QualityGrade.A, new BigDecimal("18.56"), new BigDecimal("73.85"));
        WasteListing perfectPricier = makeListing(idHigh, "Aluminium Scrap", MaterialUnit.KG, "1000", "190.00", QualityGrade.A, new BigDecimal("18.56"), new BigDecimal("73.85"));
        // Tonne listing: 1 tonne = 1000 kg >= 500 kg, ₹120,000/tonne = ₹120/kg (below min => 8), Grade B (equal => 10), far (~1200km => 1) => 30+15+20+10+8+1 = 84
        WasteListing tonneBelowBudget = makeListing(UUID.randomUUID(), "Aluminium Scrap", MaterialUnit.TONNE, "1.000", "120000.00", QualityGrade.B, new BigDecimal("28.6139"), new BigDecimal("77.2090"));
        // Above budget (₹250 > ₹200 => 0), Grade B (10), distance unknown (omitted => /95) => 75/95 = 79
        WasteListing overBudget = makeListing(UUID.randomUUID(), "Aluminium Scrap", MaterialUnit.KG, "600", "250.00", QualityGrade.B, null, null);

        when(listingRepository.findByStatusAndCategoryAndBusinessIdNot(
                ListingStatus.ACTIVE, MaterialCategory.METAL, buyerBusiness.getId()
        )).thenReturn(List.of(overBudget, perfectPricier, tonneBelowBudget, perfectCheap));
        when(dealRepository.sumConfirmedQuantitiesByListingIds(any())).thenReturn(List.of());

        PageResponse<MatchResponse> result = matchingService.findMatches(requirement.getId(), buyerPrincipal, 0, 12);
        assertEquals(4, result.totalElements());

        assertEquals(perfectCheap.getId(), result.items().get(0).listing().id());
        assertEquals(100, result.items().get(0).score());
        assertTrue(result.items().get(0).distanceKnown());

        assertEquals(perfectPricier.getId(), result.items().get(1).listing().id());
        assertEquals(100, result.items().get(1).score());

        assertEquals(tonneBelowBudget.getId(), result.items().get(2).listing().id());
        assertEquals(84, result.items().get(2).score());

        assertEquals(overBudget.getId(), result.items().get(3).listing().id());
        assertEquals(79, result.items().get(3).score());
        assertTrue(result.items().get(3).factors().stream()
                .anyMatch(f -> f.key().equals("price") && f.detail().equals("Outside budget")));
    }

    @Test
    void normalizesMaterialAndChecksUnitCompatibility() {
        assertEquals("hdpe regrind", MatchingService.normalizeMaterial("  HDPE   Regrind "));
        assertTrue(MatchingService.areUnitsCompatible(MaterialUnit.KG, MaterialUnit.TONNE));
        assertTrue(MatchingService.areUnitsCompatible(MaterialUnit.TONNE, MaterialUnit.KG));
        assertFalse(MatchingService.areUnitsCompatible(MaterialUnit.KG, MaterialUnit.PIECE));
        assertEquals(new BigDecimal("1000"), MatchingService.convertQuantity(BigDecimal.ONE, MaterialUnit.TONNE, MaterialUnit.KG));
    }
}
