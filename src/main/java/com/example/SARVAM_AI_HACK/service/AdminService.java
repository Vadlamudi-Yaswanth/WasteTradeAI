package com.example.SARVAM_AI_HACK.service;

import com.example.SARVAM_AI_HACK.dto.admin.AccountStatusRequest;
import com.example.SARVAM_AI_HACK.dto.admin.PlatformStats;
import com.example.SARVAM_AI_HACK.dto.admin.RemovalRequest;
import com.example.SARVAM_AI_HACK.dto.common.PageResponse;
import com.example.SARVAM_AI_HACK.dto.listing.ListingResponse;
import com.example.SARVAM_AI_HACK.dto.user.UserResponse;
import com.example.SARVAM_AI_HACK.entity.DealStatus;
import com.example.SARVAM_AI_HACK.entity.ListingStatus;
import com.example.SARVAM_AI_HACK.entity.RequirementStatus;
import com.example.SARVAM_AI_HACK.entity.User;
import com.example.SARVAM_AI_HACK.entity.UserRole;
import com.example.SARVAM_AI_HACK.entity.UserStatus;
import com.example.SARVAM_AI_HACK.entity.WasteListing;
import com.example.SARVAM_AI_HACK.exception.ConflictException;
import com.example.SARVAM_AI_HACK.exception.ForbiddenException;
import com.example.SARVAM_AI_HACK.exception.ResourceNotFoundException;
import com.example.SARVAM_AI_HACK.repository.BusinessRepository;
import com.example.SARVAM_AI_HACK.repository.DealRepository;
import com.example.SARVAM_AI_HACK.repository.ListingRepository;
import com.example.SARVAM_AI_HACK.repository.RequirementRepository;
import com.example.SARVAM_AI_HACK.repository.UserRepository;
import com.example.SARVAM_AI_HACK.security.AuthenticatedUser;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class AdminService {

    public static final int DEFAULT_PAGE_SIZE = 15;
    public static final int MAX_PAGE_SIZE = 50;

    private final UserRepository userRepository;
    private final BusinessRepository businessRepository;
    private final ListingRepository listingRepository;
    private final RequirementRepository requirementRepository;
    private final DealRepository dealRepository;

    @Transactional(readOnly = true)
    public PageResponse<UserResponse> listUsers(AuthenticatedUser principal, int page, int size) {
        requireAdmin(principal);
        Pageable pageable = PageRequest.of(
                Math.max(0, page),
                clampSize(size),
                Sort.by(Sort.Order.desc("createdAt"), Sort.Order.asc("id"))
        );
        Page<User> result = userRepository.findAll(pageable);
        return PageResponse.from(result, UserResponse::from);
    }

    @Transactional
    public UserResponse updateUserStatus(
            UUID userId,
            AuthenticatedUser principal,
            AccountStatusRequest request
    ) {
        requireAdmin(principal);
        User user = userRepository.findWithBusinessById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User account not found."));

        if (user.getId().equals(principal.id()) && request.status() == UserStatus.DISABLED) {
            throw new ConflictException("You cannot disable your own administrator account.");
        }

        user.setStatus(request.status());
        user = userRepository.save(user);
        log.info("Admin {} updated user {} status to {}", principal.id(), user.getId(), user.getStatus());
        return UserResponse.from(user);
    }

    @Transactional(readOnly = true)
    public PageResponse<ListingResponse> listListings(AuthenticatedUser principal, int page, int size) {
        requireAdmin(principal);
        Pageable pageable = PageRequest.of(
                Math.max(0, page),
                clampSize(size),
                Sort.by(Sort.Order.desc("createdAt"), Sort.Order.asc("id"))
        );
        Page<WasteListing> result = listingRepository.findAll(pageable);
        Map<UUID, BigDecimal> reservedByListing = loadReservedQuantities(result.getContent());
        return PageResponse.from(
                result,
                listing -> ListingResponse.from(
                        listing,
                        reservedByListing.getOrDefault(listing.getId(), BigDecimal.ZERO)
                )
        );
    }

    @Transactional
    public ListingResponse removeListing(
            UUID listingId,
            AuthenticatedUser principal,
            RemovalRequest request
    ) {
        requireAdmin(principal);
        WasteListing listing = listingRepository.findByIdForUpdate(listingId)
                .orElseThrow(() -> new ResourceNotFoundException("Listing not found."));

        if (listing.getStatus() == ListingStatus.REMOVED) {
            throw new ConflictException("This listing has already been removed.");
        }

        listing.setStatus(ListingStatus.REMOVED);
        listing = listingRepository.save(listing);
        BigDecimal reserved = dealRepository.sumConfirmedQuantityByListingId(listing.getId());
        log.info("Admin {} removed listing {} (reasonLength={})",
                principal.id(), listing.getId(), request.reason().trim().length());
        return ListingResponse.from(listing, reserved);
    }

    @Transactional(readOnly = true)
    public PlatformStats getPlatformStats(AuthenticatedUser principal) {
        requireAdmin(principal);
        return new PlatformStats(
                businessRepository.count(),
                userRepository.count(),
                userRepository.countByStatus(UserStatus.ACTIVE),
                userRepository.countByStatus(UserStatus.DISABLED),
                listingRepository.count(),
                listingRepository.countByStatus(ListingStatus.ACTIVE),
                listingRepository.countByStatus(ListingStatus.REMOVED),
                requirementRepository.countByStatus(RequirementStatus.ACTIVE),
                dealRepository.countByStatus(DealStatus.CONFIRMED),
                dealRepository.countByStatus(DealStatus.COMPLETED)
        );
    }

    private void requireAdmin(AuthenticatedUser principal) {
        if (principal == null || principal.role() != UserRole.ADMIN) {
            throw new ForbiddenException("Administrator access is required.");
        }
    }

    private Map<UUID, BigDecimal> loadReservedQuantities(List<WasteListing> listings) {
        if (listings.isEmpty()) {
            return Map.of();
        }
        List<UUID> ids = listings.stream().map(WasteListing::getId).toList();
        List<DealRepository.ListingReservation> rows = dealRepository.sumConfirmedQuantitiesByListingIds(ids);
        Map<UUID, BigDecimal> map = new HashMap<>(rows.size());
        for (DealRepository.ListingReservation row : rows) {
            map.put(row.getListingId(), row.getReservedQuantity());
        }
        return map;
    }

    private int clampSize(int size) {
        if (size <= 0) {
            return DEFAULT_PAGE_SIZE;
        }
        return Math.min(size, MAX_PAGE_SIZE);
    }
}
