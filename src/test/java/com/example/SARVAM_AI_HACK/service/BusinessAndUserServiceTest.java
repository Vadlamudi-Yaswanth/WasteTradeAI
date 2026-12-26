package com.example.SARVAM_AI_HACK.service;

import com.example.SARVAM_AI_HACK.dto.business.BusinessResponse;
import com.example.SARVAM_AI_HACK.dto.business.BusinessUpdate;
import com.example.SARVAM_AI_HACK.dto.user.UserResponse;
import com.example.SARVAM_AI_HACK.dto.user.UserUpdate;
import com.example.SARVAM_AI_HACK.entity.Business;
import com.example.SARVAM_AI_HACK.entity.User;
import com.example.SARVAM_AI_HACK.entity.UserRole;
import com.example.SARVAM_AI_HACK.entity.UserStatus;
import com.example.SARVAM_AI_HACK.exception.ForbiddenException;
import com.example.SARVAM_AI_HACK.repository.BusinessRepository;
import com.example.SARVAM_AI_HACK.repository.UserRepository;
import com.example.SARVAM_AI_HACK.security.AuthenticatedUser;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class BusinessAndUserServiceTest {

    @Test
    void updateCurrentUserUpdatesName() {
        UserRepository userRepository = mock(UserRepository.class);
        UserService userService = new UserService(userRepository);

        Business business = new Business();
        business.setId(UUID.randomUUID());
        business.setName("GreenMetal Co");

        User user = new User();
        user.setId(UUID.randomUUID());
        user.setBusiness(business);
        user.setName("Old Name");
        user.setEmail("owner@greenmetal.in");
        user.setRole(UserRole.USER);
        user.setStatus(UserStatus.ACTIVE);

        when(userRepository.findById(user.getId())).thenReturn(Optional.of(user));
        when(userRepository.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));

        AuthenticatedUser principal = new AuthenticatedUser(user.getId(), business.getId(), user.getEmail(), UserRole.USER);
        UserResponse updated = userService.updateCurrentUser(principal, new UserUpdate("  New Name "));

        assertEquals("New Name", updated.name());
        assertEquals("GreenMetal Co", updated.businessName());
    }

    @Test
    void updateBusinessEnforcesMembershipAndSavesDetails() {
        BusinessRepository businessRepository = mock(BusinessRepository.class);
        BusinessService businessService = new BusinessService(businessRepository);

        UUID ownBusinessId = UUID.randomUUID();
        UUID otherBusinessId = UUID.randomUUID();
        AuthenticatedUser principal = new AuthenticatedUser(UUID.randomUUID(), ownBusinessId, "u@example.com", UserRole.USER);

        BusinessUpdate update = new BusinessUpdate(
                "Updated Name",
                "123 Industrial Park",
                "Pune",
                "Maharashtra",
                "411001",
                new BigDecimal("18.520430"),
                new BigDecimal("73.856743")
        );

        assertThrows(
                ForbiddenException.class,
                () -> businessService.updateBusiness(otherBusinessId, principal, update)
        );

        Business existing = new Business();
        existing.setId(ownBusinessId);
        when(businessRepository.findById(ownBusinessId)).thenReturn(Optional.of(existing));
        when(businessRepository.save(any(Business.class))).thenAnswer(inv -> inv.getArgument(0));

        BusinessResponse response = businessService.updateBusiness(ownBusinessId, principal, update);

        assertEquals("Updated Name", response.name());
        assertEquals("Pune", response.city());
        assertEquals("18.520430", response.latitude());
        assertEquals("73.856743", response.longitude());
    }
}
