package com.example.SARVAM_AI_HACK.service;

import com.example.SARVAM_AI_HACK.dto.common.PageResponse;
import com.example.SARVAM_AI_HACK.dto.deal.DealResponse;
import com.example.SARVAM_AI_HACK.entity.Deal;
import com.example.SARVAM_AI_HACK.entity.DealStatus;
import com.example.SARVAM_AI_HACK.entity.WasteListing;
import com.example.SARVAM_AI_HACK.exception.ConflictException;
import com.example.SARVAM_AI_HACK.exception.ForbiddenException;
import com.example.SARVAM_AI_HACK.exception.ResourceNotFoundException;
import com.example.SARVAM_AI_HACK.repository.DealRepository;
import com.example.SARVAM_AI_HACK.repository.ListingRepository;
import com.example.SARVAM_AI_HACK.security.AuthenticatedUser;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class DealService {

    public static final int DEFAULT_PAGE_SIZE = 12;
    public static final int MAX_PAGE_SIZE = 50;

    private final DealRepository dealRepository;
    private final ListingRepository listingRepository;

    @Transactional(readOnly = true)
    public PageResponse<DealResponse> listDeals(AuthenticatedUser principal, int page, int size) {
        Pageable pageable = PageRequest.of(
                Math.max(0, page),
                clampSize(size),
                Sort.by(Sort.Order.desc("createdAt"), Sort.Order.asc("id"))
        );
        Page<Deal> result = dealRepository.findByParticipantBusinessId(principal.businessId(), pageable);
        return PageResponse.from(result, this::toResponse);
    }

    @Transactional(readOnly = true)
    public DealResponse getDeal(UUID dealId, AuthenticatedUser principal) {
        Deal deal = findDetailedOrThrow(dealId);
        requireParticipant(deal, principal);
        return toResponse(deal);
    }

    @Transactional
    public DealResponse completeDeal(UUID dealId, AuthenticatedUser principal) {
        WasteListing listing = lockListingForDeal(dealId);
        Deal deal = findDetailedOrThrow(dealId);
        requireParticipant(deal, principal);

        if (deal.getStatus() != DealStatus.CONFIRMED) {
            throw new ConflictException("Only confirmed deals can be completed. Current status: " + deal.getStatus() + ".");
        }

        BigDecimal agreedQty = deal.getOffer().getQuantity();
        BigDecimal nextRemaining = listing.getRemainingQuantity().subtract(agreedQty);
        if (nextRemaining.compareTo(BigDecimal.ZERO) < 0) {
            throw new ConflictException("Remaining stock is insufficient to complete this deal.");
        }

        listing.setRemainingQuantity(nextRemaining);
        listingRepository.save(listing);

        deal.setStatus(DealStatus.COMPLETED);
        deal = dealRepository.save(deal);

        return DealResponse.from(deal, sumReserved(listing.getId()));
    }

    @Transactional
    public DealResponse cancelDeal(UUID dealId, AuthenticatedUser principal) {
        WasteListing listing = lockListingForDeal(dealId);
        Deal deal = findDetailedOrThrow(dealId);
        requireParticipant(deal, principal);

        if (deal.getStatus() != DealStatus.CONFIRMED) {
            throw new ConflictException("Only confirmed deals can be cancelled. Current status: " + deal.getStatus() + ".");
        }

        deal.setStatus(DealStatus.CANCELLED);
        deal = dealRepository.save(deal);

        return DealResponse.from(deal, sumReserved(listing.getId()));
    }

    private WasteListing lockListingForDeal(UUID dealId) {
        Deal initial = findDetailedOrThrow(dealId);
        return listingRepository.findByIdForUpdate(initial.getOffer().getListing().getId())
                .orElseThrow(() -> new ResourceNotFoundException("Listing not found."));
    }

    private Deal findDetailedOrThrow(UUID dealId) {
        return dealRepository.findDetailedById(dealId)
                .orElseThrow(() -> new ResourceNotFoundException("Deal not found."));
    }

    private void requireParticipant(Deal deal, AuthenticatedUser principal) {
        UUID myBiz = principal.businessId();
        boolean isSupplier = deal.getOffer().getListing().getBusiness().getId().equals(myBiz);
        boolean isBuyer = deal.getOffer().getBuyerBusiness().getId().equals(myBiz);
        if (!isSupplier && !isBuyer) {
            throw new ForbiddenException("You do not have permission to access this deal.");
        }
    }

    private BigDecimal sumReserved(UUID listingId) {
        BigDecimal reserved = dealRepository.sumConfirmedQuantityByListingId(listingId);
        return reserved == null ? BigDecimal.ZERO : reserved;
    }

    private DealResponse toResponse(Deal deal) {
        UUID listingId = deal.getOffer().getListing().getId();
        return DealResponse.from(deal, sumReserved(listingId));
    }

    private int clampSize(int size) {
        if (size <= 0) {
            return DEFAULT_PAGE_SIZE;
        }
        return Math.min(size, MAX_PAGE_SIZE);
    }
}
