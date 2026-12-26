package com.example.SARVAM_AI_HACK.service;

import com.example.SARVAM_AI_HACK.dto.deal.DealResponse;
import com.example.SARVAM_AI_HACK.entity.Business;
import com.example.SARVAM_AI_HACK.entity.Deal;
import com.example.SARVAM_AI_HACK.entity.DealStatus;
import com.example.SARVAM_AI_HACK.entity.ListingStatus;
import com.example.SARVAM_AI_HACK.entity.MaterialCategory;
import com.example.SARVAM_AI_HACK.entity.MaterialUnit;
import com.example.SARVAM_AI_HACK.entity.Offer;
import com.example.SARVAM_AI_HACK.entity.OfferStatus;
import com.example.SARVAM_AI_HACK.entity.UserRole;
import com.example.SARVAM_AI_HACK.entity.WasteListing;
import com.example.SARVAM_AI_HACK.exception.ConflictException;
import com.example.SARVAM_AI_HACK.exception.ForbiddenException;
import com.example.SARVAM_AI_HACK.repository.DealRepository;
import com.example.SARVAM_AI_HACK.repository.ListingRepository;
import com.example.SARVAM_AI_HACK.security.AuthenticatedUser;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class DealServiceTest {

    private DealRepository dealRepository;
    private ListingRepository listingRepository;
    private DealService dealService;

    private Business supplierBiz;
    private Business buyerBiz;
    private AuthenticatedUser buyerPrincipal;
    private AuthenticatedUser outsiderPrincipal;
    private WasteListing listing;
    private Deal deal;

    @BeforeEach
    void setUp() {
        dealRepository = mock(DealRepository.class);
        listingRepository = mock(ListingRepository.class);
        dealService = new DealService(dealRepository, listingRepository);

        supplierBiz = new Business();
        supplierBiz.setId(UUID.randomUUID());
        supplierBiz.setName("EcoSupplier");

        buyerBiz = new Business();
        buyerBiz.setId(UUID.randomUUID());
        buyerBiz.setName("RecycleBuyer");

        buyerPrincipal = new AuthenticatedUser(UUID.randomUUID(), buyerBiz.getId(), "b@rec.in", UserRole.USER);
        outsiderPrincipal = new AuthenticatedUser(UUID.randomUUID(), UUID.randomUUID(), "o@x.in", UserRole.USER);

        listing = new WasteListing();
        listing.setId(UUID.randomUUID());
        listing.setBusiness(supplierBiz);
        listing.setCategory(MaterialCategory.METAL);
        listing.setMaterial("Aluminium Scrap");
        listing.setUnit(MaterialUnit.KG);
        listing.setRemainingQuantity(new BigDecimal("1000.000"));
        listing.setPricePerUnit(new BigDecimal("180.00"));
        listing.setStatus(ListingStatus.ACTIVE);

        Offer offer = new Offer();
        offer.setId(UUID.randomUUID());
        offer.setListing(listing);
        offer.setBuyerBusiness(buyerBiz);
        offer.setQuantity(new BigDecimal("400.000"));
        offer.setPricePerUnit(new BigDecimal("175.00"));
        offer.setStatus(OfferStatus.ACCEPTED);

        deal = new Deal();
        deal.setId(UUID.randomUUID());
        deal.setOffer(offer);
        deal.setStatus(DealStatus.CONFIRMED);
        deal.setCreatedAt(Instant.now());
        deal.setUpdatedAt(Instant.now());

        when(dealRepository.findDetailedById(deal.getId())).thenReturn(Optional.of(deal));
        when(listingRepository.findByIdForUpdate(listing.getId())).thenReturn(Optional.of(listing));
        when(dealRepository.save(any(Deal.class))).thenAnswer(inv -> inv.getArgument(0));
        when(listingRepository.save(any(WasteListing.class))).thenAnswer(inv -> inv.getArgument(0));
        when(dealRepository.sumConfirmedQuantityByListingId(listing.getId())).thenReturn(BigDecimal.ZERO);
    }

    @Test
    void completeDealSubtractsRemainingStockAndBlocksRepeat() {
        assertThrows(ForbiddenException.class, () -> dealService.completeDeal(deal.getId(), outsiderPrincipal));

        DealResponse completed = dealService.completeDeal(deal.getId(), buyerPrincipal);
        assertEquals(DealStatus.COMPLETED, completed.status());
        assertEquals("600.000", completed.remainingQuantity());
        assertEquals("600.000", listing.getRemainingQuantity().toPlainString());
        verify(listingRepository, times(2)).findByIdForUpdate(listing.getId());

        assertThrows(ConflictException.class, () -> dealService.completeDeal(deal.getId(), buyerPrincipal));
        assertThrows(ConflictException.class, () -> dealService.cancelDeal(deal.getId(), buyerPrincipal));
    }

    @Test
    void cancelDealReleasesReservationWithoutReducingRemainingStock() {
        DealResponse cancelled = dealService.cancelDeal(deal.getId(), buyerPrincipal);
        assertEquals(DealStatus.CANCELLED, cancelled.status());
        assertEquals("1000.000", cancelled.remainingQuantity());
        assertEquals("0.000", cancelled.reservedQuantity());
        assertEquals("1000.000", cancelled.availableQuantity());
        verify(listingRepository).findByIdForUpdate(listing.getId());

        assertThrows(ConflictException.class, () -> dealService.cancelDeal(deal.getId(), buyerPrincipal));
    }
}
