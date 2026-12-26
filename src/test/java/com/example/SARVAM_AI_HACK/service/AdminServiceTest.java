package com.example.SARVAM_AI_HACK.service;

import com.example.SARVAM_AI_HACK.dto.admin.AccountStatusRequest;
import com.example.SARVAM_AI_HACK.dto.admin.PlatformStats;
import com.example.SARVAM_AI_HACK.dto.admin.RemovalRequest;
import com.example.SARVAM_AI_HACK.dto.listing.ListingResponse;
import com.example.SARVAM_AI_HACK.dto.user.UserResponse;
import com.example.SARVAM_AI_HACK.entity.Business;
import com.example.SARVAM_AI_HACK.entity.DealStatus;
import com.example.SARVAM_AI_HACK.entity.ListingStatus;
import com.example.SARVAM_AI_HACK.entity.MaterialCategory;
import com.example.SARVAM_AI_HACK.entity.MaterialUnit;
import com.example.SARVAM_AI_HACK.entity.QualityGrade;
import com.example.SARVAM_AI_HACK.entity.RequirementStatus;
import com.example.SARVAM_AI_HACK.entity.User;
import com.example.SARVAM_AI_HACK.entity.UserRole;
import com.example.SARVAM_AI_HACK.entity.UserStatus;
import com.example.SARVAM_AI_HACK.entity.WasteListing;
import com.example.SARVAM_AI_HACK.exception.ConflictException;
import com.example.SARVAM_AI_HACK.exception.ForbiddenException;
import com.example.SARVAM_AI_HACK.repository.BusinessRepository;
import com.example.SARVAM_AI_HACK.repository.DealRepository;
import com.example.SARVAM_AI_HACK.repository.ListingRepository;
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
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AdminServiceTest {

    private UserRepository userRepository;
    private BusinessRepository businessRepository;
    private ListingRepository listingRepository;
    private RequirementRepository requirementRepository;
    private DealRepository dealRepository;
    private AdminService adminService;

    private AuthenticatedUser admin;
    private AuthenticatedUser regularUser;
    private Business business;

    @BeforeEach
    void setUp() {
        userRepository = mock(UserRepository.class);
        businessRepository = mock(BusinessRepository.class);
        listingRepository = mock(ListingRepository.class);
        requirementRepository = mock(RequirementRepository.class);
        dealRepository = mock(DealRepository.class);
        adminService = new AdminService(
                userRepository, businessRepository, listingRepository, requirementRepository, dealRepository
        );

        business = new Business();
        business.setId(UUID.randomUUID());
        business.setName("EcoMetals");

        admin = new AuthenticatedUser(UUID.randomUUID(), business.getId(), "admin@wt.in", UserRole.ADMIN);
        regularUser = new AuthenticatedUser(UUID.randomUUID(), business.getId(), "user@wt.in", UserRole.USER);
    }

    @Test
    void rejectsNonAdminUsersOnAllOperations() {
        assertThrows(ForbiddenException.class, () -> adminService.listUsers(regularUser, 0, 15));
        assertThrows(ForbiddenException.class, () -> adminService.listListings(regularUser, 0, 15));
        assertThrows(ForbiddenException.class, () -> adminService.getPlatformStats(regularUser));
        assertThrows(ForbiddenException.class, () -> adminService.updateUserStatus(
                UUID.randomUUID(), regularUser, new AccountStatusRequest(UserStatus.DISABLED)
        ));
        assertThrows(ForbiddenException.class, () -> adminService.removeListing(
                UUID.randomUUID(), regularUser, new RemovalRequest("Policy violation")
        ));
    }

    @Test
    void updatesOtherUserStatusAndPreventsSelfDisable() {
        User self = new User();
        self.setId(admin.id());
        self.setBusiness(business);
        self.setRole(UserRole.ADMIN);
        self.setStatus(UserStatus.ACTIVE);
        when(userRepository.findWithBusinessById(admin.id())).thenReturn(Optional.of(self));

        assertThrows(ConflictException.class, () -> adminService.updateUserStatus(
                admin.id(), admin, new AccountStatusRequest(UserStatus.DISABLED)
        ));

        User target = new User();
        target.setId(UUID.randomUUID());
        target.setBusiness(business);
        target.setName("Target User");
        target.setEmail("target@wt.in");
        target.setRole(UserRole.USER);
        target.setStatus(UserStatus.ACTIVE);
        when(userRepository.findWithBusinessById(target.getId())).thenReturn(Optional.of(target));
        when(userRepository.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));

        UserResponse updated = adminService.updateUserStatus(
                target.getId(), admin, new AccountStatusRequest(UserStatus.DISABLED)
        );
        assertEquals(UserStatus.DISABLED, updated.status());
    }

    @Test
    void removesListingUnderLockAndRejectsDoubleRemoval() {
        User owner = new User();
        owner.setId(UUID.randomUUID());
        owner.setBusiness(business);

        WasteListing listing = new WasteListing();
        listing.setId(UUID.randomUUID());
        listing.setBusiness(business);
        listing.setCreatedBy(owner);
        listing.setCategory(MaterialCategory.METAL);
        listing.setMaterial("Aluminium Scrap");
        listing.setUnit(MaterialUnit.KG);
        listing.setRemainingQuantity(new BigDecimal("500.000"));
        listing.setPricePerUnit(new BigDecimal("180.00"));
        listing.setQuality(QualityGrade.A);
        listing.setLocation("Pune");
        listing.setStatus(ListingStatus.ACTIVE);
        listing.setCreatedAt(Instant.now());
        listing.setUpdatedAt(Instant.now());

        when(listingRepository.findByIdForUpdate(listing.getId())).thenReturn(Optional.of(listing));
        when(listingRepository.save(any(WasteListing.class))).thenAnswer(inv -> inv.getArgument(0));
        when(dealRepository.sumConfirmedQuantityByListingId(listing.getId())).thenReturn(new BigDecimal("100.000"));

        ListingResponse removed = adminService.removeListing(
                listing.getId(), admin, new RemovalRequest("Inaccurate material description")
        );
        assertEquals(ListingStatus.REMOVED, removed.status());
        assertEquals("100.000", removed.reservedQuantity());
        verify(listingRepository).findByIdForUpdate(listing.getId());

        assertThrows(ConflictException.class, () -> adminService.removeListing(
                listing.getId(), admin, new RemovalRequest("Already removed")
        ));
    }

    @Test
    void returnsAccuratePlatformStats() {
        when(businessRepository.count()).thenReturn(4L);
        when(userRepository.count()).thenReturn(6L);
        when(userRepository.countByStatus(UserStatus.ACTIVE)).thenReturn(5L);
        when(userRepository.countByStatus(UserStatus.DISABLED)).thenReturn(1L);
        when(listingRepository.count()).thenReturn(10L);
        when(listingRepository.countByStatus(ListingStatus.ACTIVE)).thenReturn(7L);
        when(listingRepository.countByStatus(ListingStatus.REMOVED)).thenReturn(1L);
        when(requirementRepository.countByStatus(RequirementStatus.ACTIVE)).thenReturn(3L);
        when(dealRepository.countByStatus(DealStatus.CONFIRMED)).thenReturn(2L);
        when(dealRepository.countByStatus(DealStatus.COMPLETED)).thenReturn(5L);

        PlatformStats stats = adminService.getPlatformStats(admin);

        assertEquals(4L, stats.totalBusinesses());
        assertEquals(6L, stats.totalUsers());
        assertEquals(5L, stats.activeUsers());
        assertEquals(1L, stats.disabledUsers());
        assertEquals(7L, stats.activeListings());
        assertEquals(1L, stats.removedListings());
        assertEquals(3L, stats.activeRequirements());
        assertEquals(2L, stats.confirmedDeals());
        assertEquals(5L, stats.completedDeals());
    }
}
