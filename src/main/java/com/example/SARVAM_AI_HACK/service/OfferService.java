package com.example.SARVAM_AI_HACK.service;

import com.example.SARVAM_AI_HACK.dto.common.PageResponse;
import com.example.SARVAM_AI_HACK.dto.deal.DealResponse;
import com.example.SARVAM_AI_HACK.dto.offer.CounterRequest;
import com.example.SARVAM_AI_HACK.dto.offer.OfferHistoryResponse;
import com.example.SARVAM_AI_HACK.dto.offer.OfferRequest;
import com.example.SARVAM_AI_HACK.dto.offer.OfferResponse;
import com.example.SARVAM_AI_HACK.entity.BuyerRequirement;
import com.example.SARVAM_AI_HACK.entity.Deal;
import com.example.SARVAM_AI_HACK.entity.DealStatus;
import com.example.SARVAM_AI_HACK.entity.ListingStatus;
import com.example.SARVAM_AI_HACK.entity.Offer;
import com.example.SARVAM_AI_HACK.entity.OfferStatus;
import com.example.SARVAM_AI_HACK.entity.User;
import com.example.SARVAM_AI_HACK.entity.WasteListing;
import com.example.SARVAM_AI_HACK.exception.BadRequestException;
import com.example.SARVAM_AI_HACK.exception.ConflictException;
import com.example.SARVAM_AI_HACK.exception.ForbiddenException;
import com.example.SARVAM_AI_HACK.exception.ResourceNotFoundException;
import com.example.SARVAM_AI_HACK.repository.DealRepository;
import com.example.SARVAM_AI_HACK.repository.ListingRepository;
import com.example.SARVAM_AI_HACK.repository.OfferRepository;
import com.example.SARVAM_AI_HACK.repository.RequirementRepository;
import com.example.SARVAM_AI_HACK.repository.UserRepository;
import com.example.SARVAM_AI_HACK.security.AuthenticatedUser;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class OfferService {

    public static final int DEFAULT_PAGE_SIZE = 12;
    public static final int MAX_PAGE_SIZE = 50;

    private final OfferRepository offerRepository;
    private final ListingRepository listingRepository;
    private final RequirementRepository requirementRepository;
    private final UserRepository userRepository;
    private final DealRepository dealRepository;

    @Transactional
    public OfferResponse createOffer(AuthenticatedUser principal, OfferRequest request) {
        WasteListing listing = listingRepository.findByIdForUpdate(request.listingId())
                .orElseThrow(() -> new ResourceNotFoundException("Listing not found."));

        if (listing.getStatus() != ListingStatus.ACTIVE) {
            throw new ConflictException("Offers can only be submitted on active listings.");
        }
        if (listing.getBusiness().getId().equals(principal.businessId())) {
            throw new ForbiddenException("You cannot submit an offer on your own business listing.");
        }

        User user = userRepository.findById(principal.id())
                .orElseThrow(() -> new ResourceNotFoundException("User account not found."));

        BuyerRequirement requirement = null;
        if (request.requirementId() != null) {
            requirement = requirementRepository.findWithBusinessById(request.requirementId())
                    .orElseThrow(() -> new ResourceNotFoundException("Requirement not found."));
            if (!requirement.getBusiness().getId().equals(principal.businessId())) {
                throw new ForbiddenException("You can only link your own business requirements.");
            }
        }

        BigDecimal available = computeAvailable(listing);
        if (request.quantity().compareTo(available) > 0) {
            throw new ConflictException("Requested quantity exceeds available stock.");
        }

        Offer offer = new Offer();
        offer.setListing(listing);
        offer.setRequirement(requirement);
        offer.setBuyerBusiness(user.getBusiness());
        offer.setCreatedBy(user);
        offer.setPreviousOffer(null);
        offer.setQuantity(request.quantity());
        offer.setPricePerUnit(request.pricePerUnit());
        offer.setStatus(OfferStatus.PENDING);

        offer = offerRepository.save(offer);
        return OfferResponse.from(offer, null);
    }

    @Transactional(readOnly = true)
    public PageResponse<OfferResponse> listOffers(
            AuthenticatedUser principal,
            String direction,
            int page,
            int size
    ) {
        String key = (direction == null || direction.isBlank())
                ? "all"
                : direction.trim().toLowerCase(Locale.ROOT);
        Pageable pageable = PageRequest.of(
                Math.max(0, page),
                clampSize(size),
                Sort.by(Sort.Order.desc("createdAt"), Sort.Order.asc("id"))
        );

        Page<Offer> result = switch (key) {
            case "all" -> offerRepository.findByParticipantBusinessId(principal.businessId(), pageable);
            case "sent" -> offerRepository.findSentByBusinessId(principal.businessId(), pageable);
            case "received" -> offerRepository.findReceivedByBusinessId(principal.businessId(), pageable);
            default -> throw new BadRequestException("Invalid direction. Allowed values: all, sent, received.");
        };

        return PageResponse.from(result, this::toResponse);
    }

    @Transactional(readOnly = true)
    public OfferHistoryResponse getOfferHistory(UUID offerId, AuthenticatedUser principal) {
        Offer current = offerRepository.findDetailedById(offerId)
                .orElseThrow(() -> new ResourceNotFoundException("Offer not found."));
        requireParticipant(current, principal);

        // Walk backward to the root offer
        Offer root = current;
        Set<UUID> visited = new HashSet<>();
        visited.add(root.getId());
        while (root.getPreviousOffer() != null) {
            UUID prevId = root.getPreviousOffer().getId();
            if (!visited.add(prevId)) {
                break;
            }
            root = offerRepository.findDetailedById(prevId)
                    .orElseThrow(() -> new ResourceNotFoundException("Previous offer revision not found."));
        }

        // Walk forward chronologically from root
        List<OfferResponse> revisions = new ArrayList<>();
        Offer cursor = root;
        Set<UUID> forwardVisited = new HashSet<>();
        while (cursor != null && forwardVisited.add(cursor.getId())) {
            revisions.add(toResponse(cursor));
            Optional<Offer> next = offerRepository.findByPreviousOfferId(cursor.getId());
            cursor = next.orElse(null);
        }

        Offer latest = revisions.isEmpty() ? current : offerRepository.findDetailedById(
                revisions.get(revisions.size() - 1).id()
        ).orElse(current);

        return new OfferHistoryResponse(
                latest.getId(),
                latest.getListing().getId(),
                latest.getListing().getMaterial(),
                latest.getListing().getUnit(),
                latest.getListing().getStatus(),
                latest.getListing().getBusiness().getId(),
                latest.getListing().getBusiness().getName(),
                latest.getBuyerBusiness().getId(),
                latest.getBuyerBusiness().getName(),
                latest.getRequirement() == null ? null : latest.getRequirement().getId(),
                revisions
        );
    }

    @Transactional
    public OfferResponse counterOffer(UUID offerId, AuthenticatedUser principal, CounterRequest request) {
        WasteListing listing = lockListingForOffer(offerId);
        Offer current = findDetailedOrThrow(offerId);
        requireParticipant(current, principal);
        requireOppositeParty(current, principal, "counter");
        requireLatestPending(current);

        if (listing.getStatus() != ListingStatus.ACTIVE) {
            throw new ConflictException("Cannot counter an offer on an inactive listing.");
        }

        BigDecimal available = computeAvailable(listing);
        if (request.quantity().compareTo(available) > 0) {
            throw new ConflictException("Proposed quantity exceeds available stock.");
        }

        User user = userRepository.findById(principal.id())
                .orElseThrow(() -> new ResourceNotFoundException("User account not found."));

        current.setStatus(OfferStatus.SUPERSEDED);
        offerRepository.save(current);

        Offer counter = new Offer();
        counter.setListing(listing);
        counter.setRequirement(current.getRequirement());
        counter.setBuyerBusiness(current.getBuyerBusiness());
        counter.setCreatedBy(user);
        counter.setPreviousOffer(current);
        counter.setQuantity(request.quantity());
        counter.setPricePerUnit(request.pricePerUnit());
        counter.setStatus(OfferStatus.PENDING);

        counter = offerRepository.save(counter);
        return OfferResponse.from(counter, null);
    }

    @Transactional
    public DealResponse acceptOffer(UUID offerId, AuthenticatedUser principal) {
        WasteListing listing = lockListingForOffer(offerId);
        Offer current = findDetailedOrThrow(offerId);
        requireParticipant(current, principal);
        requireOppositeParty(current, principal, "accept");
        requireLatestPending(current);

        if (listing.getStatus() != ListingStatus.ACTIVE) {
            throw new ConflictException("Cannot accept an offer on an inactive listing.");
        }
        if (dealRepository.existsByOfferId(current.getId())) {
            throw new ConflictException("A deal already exists for this offer.");
        }

        BigDecimal reservedBefore = sumReserved(listing.getId());
        BigDecimal available = listing.getRemainingQuantity().subtract(reservedBefore).max(BigDecimal.ZERO);
        if (current.getQuantity().compareTo(available) > 0) {
            throw new ConflictException("Insufficient available stock to accept this offer.");
        }

        current.setStatus(OfferStatus.ACCEPTED);
        offerRepository.save(current);

        Deal deal = new Deal();
        deal.setOffer(current);
        deal.setStatus(DealStatus.CONFIRMED);
        deal = dealRepository.save(deal);

        BigDecimal reservedAfter = reservedBefore.add(current.getQuantity());
        return DealResponse.from(deal, reservedAfter);
    }

    @Transactional
    public OfferResponse rejectOffer(UUID offerId, AuthenticatedUser principal) {
        lockListingForOffer(offerId);
        Offer current = findDetailedOrThrow(offerId);
        requireParticipant(current, principal);
        requireOppositeParty(current, principal, "reject");
        requireLatestPending(current);

        current.setStatus(OfferStatus.REJECTED);
        current = offerRepository.save(current);
        return OfferResponse.from(current, null);
    }

    @Transactional
    public OfferResponse withdrawOffer(UUID offerId, AuthenticatedUser principal) {
        lockListingForOffer(offerId);
        Offer current = findDetailedOrThrow(offerId);
        requireParticipant(current, principal);
        if (!current.getCreatedBy().getBusiness().getId().equals(principal.businessId())) {
            throw new ForbiddenException("Only the business that proposed this offer can withdraw it.");
        }
        requireLatestPending(current);

        current.setStatus(OfferStatus.WITHDRAWN);
        current = offerRepository.save(current);
        return OfferResponse.from(current, null);
    }

    private WasteListing lockListingForOffer(UUID offerId) {
        Offer initial = offerRepository.findDetailedById(offerId)
                .orElseThrow(() -> new ResourceNotFoundException("Offer not found."));
        return listingRepository.findByIdForUpdate(initial.getListing().getId())
                .orElseThrow(() -> new ResourceNotFoundException("Listing not found."));
    }

    private Offer findDetailedOrThrow(UUID offerId) {
        return offerRepository.findDetailedById(offerId)
                .orElseThrow(() -> new ResourceNotFoundException("Offer not found."));
    }

    private void requireParticipant(Offer offer, AuthenticatedUser principal) {
        UUID myBiz = principal.businessId();
        boolean isSupplier = offer.getListing().getBusiness().getId().equals(myBiz);
        boolean isBuyer = offer.getBuyerBusiness().getId().equals(myBiz);
        if (!isSupplier && !isBuyer) {
            throw new ForbiddenException("You do not have permission to access this offer.");
        }
    }

    private void requireOppositeParty(Offer offer, AuthenticatedUser principal, String action) {
        if (offer.getCreatedBy().getBusiness().getId().equals(principal.businessId())) {
            throw new ForbiddenException("You cannot " + action + " your own offer revision.");
        }
    }

    private void requireLatestPending(Offer offer) {
        if (offer.getStatus() != OfferStatus.PENDING) {
            throw new ConflictException("Only pending offers can be updated. Current status: " + offer.getStatus() + ".");
        }
        if (offerRepository.existsByPreviousOfferId(offer.getId())) {
            throw new ConflictException("A newer revision exists. Please act on the latest pending offer.");
        }
    }

    private BigDecimal sumReserved(UUID listingId) {
        BigDecimal reserved = dealRepository.sumConfirmedQuantityByListingId(listingId);
        return reserved == null ? BigDecimal.ZERO : reserved;
    }

    private BigDecimal computeAvailable(WasteListing listing) {
        return listing.getRemainingQuantity()
                .subtract(sumReserved(listing.getId()))
                .max(BigDecimal.ZERO);
    }

    private OfferResponse toResponse(Offer offer) {
        UUID dealId = offer.getStatus() == OfferStatus.ACCEPTED
                ? dealRepository.findByOfferId(offer.getId()).map(Deal::getId).orElse(null)
                : null;
        return OfferResponse.from(offer, dealId);
    }

    private int clampSize(int size) {
        if (size <= 0) {
            return DEFAULT_PAGE_SIZE;
        }
        return Math.min(size, MAX_PAGE_SIZE);
    }
}
