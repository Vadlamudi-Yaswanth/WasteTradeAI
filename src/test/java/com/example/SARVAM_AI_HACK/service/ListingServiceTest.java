package com.example.SARVAM_AI_HACK.service;

import com.example.SARVAM_AI_HACK.dto.listing.ListingRequest;
import com.example.SARVAM_AI_HACK.dto.listing.ListingResponse;
import com.example.SARVAM_AI_HACK.entity.*;
import com.example.SARVAM_AI_HACK.exception.ConflictException;
import com.example.SARVAM_AI_HACK.exception.ForbiddenException;
import com.example.SARVAM_AI_HACK.repository.*;
import com.example.SARVAM_AI_HACK.security.AuthenticatedUser;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class ListingServiceTest {

    private ListingRepository listingRepository;
    private BusinessRepository businessRepository;
    private UserRepository userRepository;
    private OfferRepository offerRepository;
    private DealRepository dealRepository;
    private ImageService imageService;
    private ListingService listingService;

    private Business business;
    private User user;
    private AuthenticatedUser owner;
    private AuthenticatedUser other;

    @BeforeEach
    void setUp() {
        listingRepository = mock(ListingRepository.class);
        businessRepository = mock(BusinessRepository.class);
        userRepository = mock(UserRepository.class);
        offerRepository = mock(OfferRepository.class);
        dealRepository = mock(DealRepository.class);
        imageService = mock(ImageService.class);
        listingService = new ListingService(
                listingRepository, businessRepository, userRepository,
                offerRepository, dealRepository, imageService
        );

        business = new Business();
        business.setId(UUID.randomUUID());
        business.setName("EcoMetals Pvt Ltd");

        user = new User();
        user.setId(UUID.randomUUID());
        user.setBusiness(business);

        owner = new AuthenticatedUser(user.getId(), business.getId(), "owner@eco.in", UserRole.USER);
        other = new AuthenticatedUser(UUID.randomUUID(), UUID.randomUUID(), "other@co.in", UserRole.USER);

        when(dealRepository.sumConfirmedQuantityByListingId(any())).thenReturn(BigDecimal.ZERO);
        when(listingRepository.save(any(WasteListing.class))).thenAnswer(inv -> {
            WasteListing l = inv.getArgument(0);
            if (l.getId() == null) l.setId(UUID.randomUUID());
            return l;
        });
    }

    private ListingRequest sampleRequest(String material, MaterialUnit unit, String qty, ListingStatus status) {
        return new ListingRequest(
                MaterialCategory.METAL, material, unit,
                new BigDecimal(qty), new BigDecimal("185.50"), QualityGrade.A,
                "Clean sorted industrial scrap", "Pune, Maharashtra",
                null, null, status
        );
    }

    @Test
    void createDraftAndPublishAndPauseResumeAndClose() {
        when(businessRepository.findById(business.getId())).thenReturn(Optional.of(business));
        when(userRepository.findById(user.getId())).thenReturn(Optional.of(user));

        ListingResponse draft = listingService.createDraft(owner, sampleRequest("Aluminium", MaterialUnit.KG, "1000.000", null));
        assertEquals(ListingStatus.DRAFT, draft.status());
        assertEquals("1000.000", draft.availableQuantity());

        WasteListing entity = new WasteListing();
        entity.setId(draft.id());
        entity.setBusiness(business);
        entity.setCreatedBy(user);
        entity.setCategory(MaterialCategory.METAL);
        entity.setMaterial("Aluminium");
        entity.setUnit(MaterialUnit.KG);
        entity.setRemainingQuantity(new BigDecimal("1000.000"));
        entity.setPricePerUnit(new BigDecimal("185.50"));
        entity.setQuality(QualityGrade.A);
        entity.setDescription("Clean");
        entity.setLocation("Pune");
        entity.setStatus(ListingStatus.DRAFT);

        when(listingRepository.findById(draft.id())).thenReturn(Optional.of(entity));
        when(listingRepository.findByIdForUpdate(draft.id())).thenReturn(Optional.of(entity));

        ListingResponse published = listingService.publishListing(draft.id(), owner);
        assertEquals(ListingStatus.ACTIVE, published.status());

        ListingResponse paused = listingService.updateListing(
                draft.id(), owner, sampleRequest("Aluminium", MaterialUnit.KG, "1000.000", ListingStatus.PAUSED)
        );
        assertEquals(ListingStatus.PAUSED, paused.status());

        ListingResponse closed = listingService.closeListing(draft.id(), owner);
        assertEquals(ListingStatus.CLOSED, closed.status());
    }

    @Test
    void enforcesOwnershipAndBlocksUnsafeEditsAndDeletes() {
        WasteListing entity = new WasteListing();
        entity.setId(UUID.randomUUID());
        entity.setBusiness(business);
        entity.setCreatedBy(user);
        entity.setMaterial("Copper");
        entity.setUnit(MaterialUnit.KG);
        entity.setRemainingQuantity(new BigDecimal("500.000"));
        entity.setPricePerUnit(new BigDecimal("420.00"));
        entity.setQuality(QualityGrade.A);
        entity.setStatus(ListingStatus.ACTIVE);

        when(listingRepository.findById(entity.getId())).thenReturn(Optional.of(entity));
        when(listingRepository.findByIdForUpdate(entity.getId())).thenReturn(Optional.of(entity));
        when(offerRepository.existsByListingId(entity.getId())).thenReturn(true);
        when(dealRepository.sumConfirmedQuantityByListingId(entity.getId())).thenReturn(new BigDecimal("200.000"));

        // Other business cannot update or close
        assertThrows(ForbiddenException.class, () -> listingService.updateListing(
                entity.getId(), other, sampleRequest("Copper", MaterialUnit.KG, "500.000", null)
        ));
        assertThrows(ForbiddenException.class, () -> listingService.closeListing(entity.getId(), other));

        // Cannot change material once offers exist
        assertThrows(ConflictException.class, () -> listingService.updateListing(
                entity.getId(), owner, sampleRequest("Brass", MaterialUnit.KG, "500.000", null)
        ));

        // Cannot reduce quantity below confirmed reservations (200)
        assertThrows(ConflictException.class, () -> listingService.updateListing(
                entity.getId(), owner, sampleRequest("Copper", MaterialUnit.KG, "100.000", null)
        ));

        // Cannot delete active listing
        assertThrows(ConflictException.class, () -> listingService.deleteDraft(entity.getId(), owner));
    }
}
