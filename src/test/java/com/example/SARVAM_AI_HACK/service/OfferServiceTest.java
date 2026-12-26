package com.example.SARVAM_AI_HACK.service;

import com.example.SARVAM_AI_HACK.dto.deal.DealResponse;
import com.example.SARVAM_AI_HACK.dto.offer.CounterRequest;
import com.example.SARVAM_AI_HACK.dto.offer.OfferHistoryResponse;
import com.example.SARVAM_AI_HACK.dto.offer.OfferRequest;
import com.example.SARVAM_AI_HACK.dto.offer.OfferResponse;
import com.example.SARVAM_AI_HACK.entity.Business;
import com.example.SARVAM_AI_HACK.entity.Deal;
import com.example.SARVAM_AI_HACK.entity.DealStatus;
import com.example.SARVAM_AI_HACK.entity.ListingStatus;
import com.example.SARVAM_AI_HACK.entity.MaterialCategory;
import com.example.SARVAM_AI_HACK.entity.MaterialUnit;
import com.example.SARVAM_AI_HACK.entity.Offer;
import com.example.SARVAM_AI_HACK.entity.OfferStatus;
import com.example.SARVAM_AI_HACK.entity.QualityGrade;
import com.example.SARVAM_AI_HACK.entity.User;
import com.example.SARVAM_AI_HACK.entity.UserRole;
import com.example.SARVAM_AI_HACK.entity.WasteListing;
import com.example.SARVAM_AI_HACK.exception.ConflictException;
import com.example.SARVAM_AI_HACK.exception.ForbiddenException;
import com.example.SARVAM_AI_HACK.repository.DealRepository;
import com.example.SARVAM_AI_HACK.repository.ListingRepository;
import com.example.SARVAM_AI_HACK.repository.OfferRepository;
import com.example.SARVAM_AI_HACK.repository.RequirementRepository;
import com.example.SARVAM_AI_HACK.repository.UserRepository;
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

class OfferServiceTest {

    private OfferRepository offerRepository;
    private ListingRepository listingRepository;
    private RequirementRepository requirementRepository;
    private UserRepository userRepository;
    private DealRepository dealRepository;
    private OfferService offerService;

    private Business supplierBiz;
    private Business buyerBiz;
    private User supplierUser;
    private User buyerUser;
    private AuthenticatedUser supplierPrincipal;
    private AuthenticatedUser buyerPrincipal;
    private AuthenticatedUser outsiderPrincipal;
    private WasteListing listing;

    @BeforeEach
    void setUp() {
        offerRepository = mock(OfferRepository.class);
        listingRepository = mock(ListingRepository.class);
        requirementRepository = mock(RequirementRepository.class);
        userRepository = mock(UserRepository.class);
        dealRepository = mock(DealRepository.class);
        offerService = new OfferService(
                offerRepository, listingRepository, requirementRepository, userRepository, dealRepository
        );

        supplierBiz = new Business();
        supplierBiz.setId(UUID.randomUUID());
        supplierBiz.setName("EcoSupplier");

        buyerBiz = new Business();
        buyerBiz.setId(UUID.randomUUID());
        buyerBiz.setName("RecycleBuyer");

        supplierUser = new User();
        supplierUser.setId(UUID.randomUUID());
        supplierUser.setName("Sam Supplier");
        supplierUser.setBusiness(supplierBiz);

        buyerUser = new User();
        buyerUser.setId(UUID.randomUUID());
        buyerUser.setName("Bea Buyer");
        buyerUser.setBusiness(buyerBiz);

        supplierPrincipal = new AuthenticatedUser(supplierUser.getId(), supplierBiz.getId(), "s@eco.in", UserRole.USER);
        buyerPrincipal = new AuthenticatedUser(buyerUser.getId(), buyerBiz.getId(), "b@rec.in", UserRole.USER);
        outsiderPrincipal = new AuthenticatedUser(UUID.randomUUID(), UUID.randomUUID(), "o@x.in", UserRole.USER);

        listing = new WasteListing();
        listing.setId(UUID.randomUUID());
        listing.setBusiness(supplierBiz);
        listing.setCategory(MaterialCategory.METAL);
        listing.setMaterial("Aluminium Scrap");
        listing.setUnit(MaterialUnit.KG);
        listing.setRemainingQuantity(new BigDecimal("1000.000"));
        listing.setPricePerUnit(new BigDecimal("180.00"));
        listing.setQuality(QualityGrade.A);
        listing.setStatus(ListingStatus.ACTIVE);

        when(listingRepository.findByIdForUpdate(listing.getId())).thenReturn(Optional.of(listing));
        when(userRepository.findById(buyerUser.getId())).thenReturn(Optional.of(buyerUser));
        when(userRepository.findById(supplierUser.getId())).thenReturn(Optional.of(supplierUser));
        when(dealRepository.sumConfirmedQuantityByListingId(listing.getId())).thenReturn(BigDecimal.ZERO);
        when(offerRepository.save(any(Offer.class))).thenAnswer(inv -> {
            Offer o = inv.getArgument(0);
            if (o.getId() == null) o.setId(UUID.randomUUID());
            if (o.getCreatedAt() == null) o.setCreatedAt(Instant.now());
            return o;
        });
        when(dealRepository.save(any(Deal.class))).thenAnswer(inv -> {
            Deal d = inv.getArgument(0);
            if (d.getId() == null) d.setId(UUID.randomUUID());
            if (d.getCreatedAt() == null) d.setCreatedAt(Instant.now());
            if (d.getUpdatedAt() == null) d.setUpdatedAt(Instant.now());
            return d;
        });
    }

    private Offer makeOffer(UUID id, User author, Offer previous, String qty, String price, OfferStatus status) {
        Offer o = new Offer();
        o.setId(id);
        o.setListing(listing);
        o.setBuyerBusiness(buyerBiz);
        o.setCreatedBy(author);
        o.setPreviousOffer(previous);
        o.setQuantity(new BigDecimal(qty));
        o.setPricePerUnit(new BigDecimal(price));
        o.setStatus(status);
        o.setCreatedAt(Instant.now());
        return o;
    }

    @Test
    void createOfferValidatesOwnershipStockAndStatus() {
        // Self-trading rejected
        assertThrows(ForbiddenException.class, () -> offerService.createOffer(
                supplierPrincipal, new OfferRequest(listing.getId(), null, new BigDecimal("100"), new BigDecimal("180"))
        ));

        // Exceeds available stock rejected
        assertThrows(ConflictException.class, () -> offerService.createOffer(
                buyerPrincipal, new OfferRequest(listing.getId(), null, new BigDecimal("1500"), new BigDecimal("180"))
        ));

        // Valid offer succeeds
        OfferResponse created = offerService.createOffer(
                buyerPrincipal, new OfferRequest(listing.getId(), null, new BigDecimal("400.000"), new BigDecimal("175.00"))
        );
        assertEquals(OfferStatus.PENDING, created.status());
        assertEquals("70000.00", created.totalValue());
        verify(listingRepository, times(3)).findByIdForUpdate(listing.getId());
    }

    @Test
    void counterCreatesImmutableChainAndSupersedesPriorOffer() {
        Offer root = makeOffer(UUID.randomUUID(), buyerUser, null, "400.000", "170.00", OfferStatus.PENDING);
        when(offerRepository.findDetailedById(root.getId())).thenReturn(Optional.of(root));
        when(offerRepository.existsByPreviousOfferId(root.getId())).thenReturn(false);

        // Proposer cannot counter own offer
        assertThrows(ForbiddenException.class, () -> offerService.counterOffer(
                root.getId(), buyerPrincipal, new CounterRequest(new BigDecimal("400"), new BigDecimal("172"))
        ));

        OfferResponse counter = offerService.counterOffer(
                root.getId(), supplierPrincipal, new CounterRequest(new BigDecimal("400.000"), new BigDecimal("178.00"))
        );
        assertEquals(OfferStatus.SUPERSEDED, root.getStatus());
        assertEquals(OfferStatus.PENDING, counter.status());
        assertEquals(root.getId(), counter.previousOfferId());

        // History returns both revisions chronologically
        Offer counterEntity = makeOffer(counter.id(), supplierUser, root, "400.000", "178.00", OfferStatus.PENDING);
        when(offerRepository.findDetailedById(counter.id())).thenReturn(Optional.of(counterEntity));
        when(offerRepository.findByPreviousOfferId(root.getId())).thenReturn(Optional.of(counterEntity));
        when(offerRepository.findByPreviousOfferId(counter.id())).thenReturn(Optional.empty());

        OfferHistoryResponse history = offerService.getOfferHistory(counter.id(), buyerPrincipal);
        assertEquals(2, history.revisions().size());
        assertEquals(root.getId(), history.revisions().get(0).id());
        assertEquals(counter.id(), history.revisions().get(1).id());

        // Outsider cannot view history
        assertThrows(ForbiddenException.class, () -> offerService.getOfferHistory(counter.id(), outsiderPrincipal));
    }

    @Test
    void acceptLocksListingChecksStockAndPreventsDuplicateOrOverAllocation() {
        Offer offer = makeOffer(UUID.randomUUID(), buyerUser, null, "600.000", "180.00", OfferStatus.PENDING);
        when(offerRepository.findDetailedById(offer.getId())).thenReturn(Optional.of(offer));
        when(offerRepository.existsByPreviousOfferId(offer.getId())).thenReturn(false);
        when(dealRepository.existsByOfferId(offer.getId())).thenReturn(false);

        // Insufficient available stock (500 already reserved out of 1000 => only 500 available)
        when(dealRepository.sumConfirmedQuantityByListingId(listing.getId())).thenReturn(new BigDecimal("500.000"));
        assertThrows(ConflictException.class, () -> offerService.acceptOffer(offer.getId(), supplierPrincipal));

        // Enough stock => creates CONFIRMED deal & reserves 600
        when(dealRepository.sumConfirmedQuantityByListingId(listing.getId())).thenReturn(new BigDecimal("200.000"));
        DealResponse deal = offerService.acceptOffer(offer.getId(), supplierPrincipal);
        assertEquals(OfferStatus.ACCEPTED, offer.getStatus());
        assertEquals(DealStatus.CONFIRMED, deal.status());
        assertEquals("800.000", deal.reservedQuantity());
        assertEquals("200.000", deal.availableQuantity());

        // Repeated acceptance rejected
        assertThrows(ConflictException.class, () -> offerService.acceptOffer(offer.getId(), supplierPrincipal));
    }

    @Test
    void rejectAndWithdrawRespectPartyRules() {
        Offer offer = makeOffer(UUID.randomUUID(), buyerUser, null, "300.000", "175.00", OfferStatus.PENDING);
        when(offerRepository.findDetailedById(offer.getId())).thenReturn(Optional.of(offer));
        when(offerRepository.existsByPreviousOfferId(offer.getId())).thenReturn(false);

        // Supplier cannot withdraw buyer's offer
        assertThrows(ForbiddenException.class, () -> offerService.withdrawOffer(offer.getId(), supplierPrincipal));
        // Buyer cannot reject own offer
        assertThrows(ForbiddenException.class, () -> offerService.rejectOffer(offer.getId(), buyerPrincipal));

        OfferResponse withdrawn = offerService.withdrawOffer(offer.getId(), buyerPrincipal);
        assertEquals(OfferStatus.WITHDRAWN, withdrawn.status());
        assertThrows(ConflictException.class, () -> offerService.rejectOffer(offer.getId(), supplierPrincipal));
    }
}
