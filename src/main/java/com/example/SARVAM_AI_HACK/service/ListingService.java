package com.example.SARVAM_AI_HACK.service;

import com.example.SARVAM_AI_HACK.dto.common.PageResponse;
import com.example.SARVAM_AI_HACK.dto.listing.ImageResponse;
import com.example.SARVAM_AI_HACK.dto.listing.ListingRequest;
import com.example.SARVAM_AI_HACK.dto.listing.ListingResponse;
import com.example.SARVAM_AI_HACK.entity.Business;
import com.example.SARVAM_AI_HACK.entity.ListingStatus;
import com.example.SARVAM_AI_HACK.entity.User;
import com.example.SARVAM_AI_HACK.entity.WasteListing;
import com.example.SARVAM_AI_HACK.exception.ConflictException;
import com.example.SARVAM_AI_HACK.exception.ForbiddenException;
import com.example.SARVAM_AI_HACK.exception.ResourceNotFoundException;
import com.example.SARVAM_AI_HACK.repository.BusinessRepository;
import com.example.SARVAM_AI_HACK.repository.DealRepository;
import com.example.SARVAM_AI_HACK.repository.ListingRepository;
import com.example.SARVAM_AI_HACK.repository.OfferRepository;
import com.example.SARVAM_AI_HACK.repository.UserRepository;
import com.example.SARVAM_AI_HACK.security.AuthenticatedUser;
import com.example.SARVAM_AI_HACK.validation.CoordinateValidator;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.math.BigDecimal;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class ListingService {

    private static final int MAX_PAGE_SIZE = 50;

    private final ListingRepository listingRepository;
    private final BusinessRepository businessRepository;
    private final UserRepository userRepository;
    private final OfferRepository offerRepository;
    private final DealRepository dealRepository;
    private final ImageService imageService;

    @Transactional
    public ListingResponse createDraft(AuthenticatedUser principal, ListingRequest request) {
        CoordinateValidator.validatePair(request.latitude(), request.longitude());

        Business business = businessRepository.findById(principal.businessId())
                .orElseThrow(() -> new ResourceNotFoundException("Business not found."));
        User user = userRepository.findById(principal.id())
                .orElseThrow(() -> new ResourceNotFoundException("User not found."));

        WasteListing listing = new WasteListing();
        listing.setBusiness(business);
        listing.setCreatedBy(user);
        listing.setCategory(request.category());
        listing.setMaterial(request.material().trim());
        listing.setUnit(request.unit());
        listing.setRemainingQuantity(request.quantity());
        listing.setPricePerUnit(request.pricePerUnit());
        listing.setQuality(request.quality());
        listing.setDescription(request.description().trim());
        listing.setLocation(request.location().trim());
        listing.setLatitude(request.latitude());
        listing.setLongitude(request.longitude());
        listing.setStatus(ListingStatus.DRAFT);

        listing = listingRepository.save(listing);
        return ListingResponse.from(listing, BigDecimal.ZERO);
    }

    @Transactional(readOnly = true)
    public PageResponse<ListingResponse> getMyListings(AuthenticatedUser principal, int page, int size) {
        Pageable pageable = PageRequest.of(
                Math.max(0, page),
                clampSize(size),
                Sort.by(Sort.Direction.DESC, "createdAt")
        );
        Page<WasteListing> result = listingRepository.findByBusinessId(principal.businessId(), pageable);
        return PageResponse.from(result, this::toResponse);
    }

    @Transactional(readOnly = true)
    public ListingResponse getListing(UUID listingId, AuthenticatedUser principal) {
        WasteListing listing = findByIdOrThrow(listingId);
        boolean isOwner = listing.getBusiness().getId().equals(principal.businessId());
        if (!isOwner && listing.getStatus() != ListingStatus.ACTIVE) {
            throw new ForbiddenException("This listing is not publicly available.");
        }
        return toResponse(listing);
    }

    @Transactional
    public ListingResponse updateListing(
            UUID listingId,
            AuthenticatedUser principal,
            ListingRequest request
    ) {
        WasteListing listing = findOwnedListingForUpdate(listingId, principal);
        if (listing.getStatus() == ListingStatus.CLOSED || listing.getStatus() == ListingStatus.REMOVED) {
            throw new ConflictException("Closed or removed listings cannot be edited.");
        }

        CoordinateValidator.validatePair(request.latitude(), request.longitude());

        String trimmedMaterial = request.material().trim();
        boolean offersExist = offerRepository.existsByListingId(listing.getId());
        if (offersExist && (!listing.getMaterial().equalsIgnoreCase(trimmedMaterial)
                || listing.getUnit() != request.unit())) {
            throw new ConflictException("Material and unit cannot be changed once offers exist.");
        }

        BigDecimal reserved = dealRepository.sumConfirmedQuantityByListingId(listing.getId());
        if (request.quantity().compareTo(reserved) < 0) {
            throw new ConflictException("Quantity cannot be reduced below confirmed reservations.");
        }

        if (request.status() != null && request.status() != listing.getStatus()) {
            boolean allowedPauseResume =
                    (listing.getStatus() == ListingStatus.ACTIVE && request.status() == ListingStatus.PAUSED)
                            || (listing.getStatus() == ListingStatus.PAUSED && request.status() == ListingStatus.ACTIVE);
            if (!allowedPauseResume) {
                throw new ConflictException(
                        "Invalid listing status transition from " + listing.getStatus() + " to " + request.status() + "."
                );
            }
            listing.setStatus(request.status());
        }

        listing.setCategory(request.category());
        listing.setMaterial(trimmedMaterial);
        listing.setUnit(request.unit());
        listing.setRemainingQuantity(request.quantity());
        listing.setPricePerUnit(request.pricePerUnit());
        listing.setQuality(request.quality());
        listing.setDescription(request.description().trim());
        listing.setLocation(request.location().trim());
        listing.setLatitude(request.latitude());
        listing.setLongitude(request.longitude());

        listing = listingRepository.save(listing);
        return ListingResponse.from(listing, reserved);
    }

    @Transactional
    public ListingResponse publishListing(UUID listingId, AuthenticatedUser principal) {
        WasteListing listing = findOwnedListingForUpdate(listingId, principal);
        if (listing.getStatus() != ListingStatus.DRAFT) {
            throw new ConflictException("Only draft listings can be published.");
        }
        listing.setStatus(ListingStatus.ACTIVE);
        listing = listingRepository.save(listing);
        return toResponse(listing);
    }

    @Transactional
    public ListingResponse closeListing(UUID listingId, AuthenticatedUser principal) {
        WasteListing listing = findOwnedListingForUpdate(listingId, principal);
        if (listing.getStatus() == ListingStatus.CLOSED || listing.getStatus() == ListingStatus.REMOVED) {
            throw new ConflictException("This listing is already closed or removed.");
        }
        listing.setStatus(ListingStatus.CLOSED);
        listing = listingRepository.save(listing);
        return toResponse(listing);
    }

    @Transactional
    public void deleteDraft(UUID listingId, AuthenticatedUser principal) {
        WasteListing listing = findOwnedListingForUpdate(listingId, principal);
        if (listing.getStatus() != ListingStatus.DRAFT) {
            throw new ConflictException("Only draft listings can be deleted. Close published listings instead.");
        }
        if (offerRepository.existsByListingId(listing.getId())) {
            throw new ConflictException("Listings referenced by offers cannot be deleted.");
        }
        String oldImageKey = listing.getImageKey();
        listingRepository.delete(listing);
        imageService.deleteQuietly(oldImageKey);
    }

    @Transactional
    public ImageResponse uploadImage(UUID listingId, AuthenticatedUser principal, MultipartFile file) {
        WasteListing listing = findOwnedListing(listingId, principal);
        if (listing.getStatus() == ListingStatus.CLOSED || listing.getStatus() == ListingStatus.REMOVED) {
            throw new ConflictException("Images cannot be changed on closed or removed listings.");
        }

        String previousKey = listing.getImageKey();
        ImageService.StoredImage stored = imageService.storeListingImage(file);
        listing.setImageKey(stored.imageKey());
        listingRepository.save(listing);
        imageService.deleteQuietly(previousKey);

        return new ImageResponse(
                listing.getId(),
                "/api/v1/listings/" + listing.getId() + "/image",
                stored.contentType(),
                stored.sizeBytes()
        );
    }

    @Transactional(readOnly = true)
    public ImageService.LoadedImage loadListingImage(UUID listingId, AuthenticatedUser principal) {
        WasteListing listing = findByIdOrThrow(listingId);
        boolean isOwner = listing.getBusiness().getId().equals(principal.businessId());
        if (!isOwner && listing.getStatus() != ListingStatus.ACTIVE) {
            throw new ForbiddenException("This listing image is not available.");
        }
        return imageService.loadImage(listing.getImageKey());
    }

    private ListingResponse toResponse(WasteListing listing) {
        BigDecimal reserved = dealRepository.sumConfirmedQuantityByListingId(listing.getId());
        return ListingResponse.from(listing, reserved);
    }

    private WasteListing findByIdOrThrow(UUID id) {
        return listingRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Listing not found."));
    }

    private WasteListing findOwnedListing(UUID id, AuthenticatedUser principal) {
        WasteListing listing = findByIdOrThrow(id);
        if (!listing.getBusiness().getId().equals(principal.businessId())) {
            throw new ForbiddenException("You do not have permission to manage this listing.");
        }
        return listing;
    }

    private WasteListing findOwnedListingForUpdate(UUID id, AuthenticatedUser principal) {
        WasteListing listing = listingRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new ResourceNotFoundException("Listing not found."));
        if (!listing.getBusiness().getId().equals(principal.businessId())) {
            throw new ForbiddenException("You do not have permission to manage this listing.");
        }
        return listing;
    }

    private int clampSize(int size) {
        if (size <= 0) return 12;
        return Math.min(size, MAX_PAGE_SIZE);
    }
}
