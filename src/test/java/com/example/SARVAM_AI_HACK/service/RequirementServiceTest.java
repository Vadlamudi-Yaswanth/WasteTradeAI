package com.example.SARVAM_AI_HACK.service;

import com.example.SARVAM_AI_HACK.dto.requirement.RequirementRequest;
import com.example.SARVAM_AI_HACK.dto.requirement.RequirementResponse;
import com.example.SARVAM_AI_HACK.entity.*;
import com.example.SARVAM_AI_HACK.exception.BadRequestException;
import com.example.SARVAM_AI_HACK.exception.ConflictException;
import com.example.SARVAM_AI_HACK.exception.ForbiddenException;
import com.example.SARVAM_AI_HACK.repository.BusinessRepository;
import com.example.SARVAM_AI_HACK.repository.RequirementRepository;
import com.example.SARVAM_AI_HACK.repository.UserRepository;
import com.example.SARVAM_AI_HACK.security.AuthenticatedUser;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class RequirementServiceTest {

    private RequirementRepository requirementRepository;
    private BusinessRepository businessRepository;
    private UserRepository userRepository;
    private RequirementService requirementService;
    private Business business;
    private User user;
    private AuthenticatedUser owner;
    private AuthenticatedUser other;

    @BeforeEach
    void setUp() {
        requirementRepository = mock(RequirementRepository.class);
        businessRepository = mock(BusinessRepository.class);
        userRepository = mock(UserRepository.class);
        requirementService = new RequirementService(requirementRepository, businessRepository, userRepository);

        business = new Business();
        business.setId(UUID.randomUUID());
        business.setName("RecycleHub");

        user = new User();
        user.setId(UUID.randomUUID());
        user.setBusiness(business);

        owner = new AuthenticatedUser(user.getId(), business.getId(), "buyer@hub.in", UserRole.USER);
        other = new AuthenticatedUser(UUID.randomUUID(), UUID.randomUUID(), "other@co.in", UserRole.USER);

        when(businessRepository.findById(business.getId())).thenReturn(Optional.of(business));
        when(userRepository.findById(user.getId())).thenReturn(Optional.of(user));
        when(requirementRepository.save(any(BuyerRequirement.class))).thenAnswer(inv -> {
            BuyerRequirement r = inv.getArgument(0);
            if (r.getId() == null) r.setId(UUID.randomUUID());
            return r;
        });
    }

    @Test
    void createPublishAndCloseRequirement() {
        RequirementRequest req = new RequirementRequest(
                MaterialCategory.PLASTIC, "HDPE Regrind", MaterialUnit.KG,
                new BigDecimal("2500.000"), QualityGrade.B,
                new BigDecimal("60.00"), new BigDecimal("85.00"),
                "Ahmedabad, Gujarat", null, null, "Washed pellets preferred"
        );

        RequirementResponse created = requirementService.createDraft(owner, req);
        assertEquals(RequirementStatus.DRAFT, created.status());
        assertEquals("60.00", created.minPrice());
        assertEquals("85.00", created.maxPrice());

        BuyerRequirement entity = new BuyerRequirement();
        entity.setId(created.id());
        entity.setBusiness(business);
        entity.setCreatedBy(user);
        entity.setCategory(MaterialCategory.PLASTIC);
        entity.setMaterial("HDPE Regrind");
        entity.setUnit(MaterialUnit.KG);
        entity.setQuantity(new BigDecimal("2500.000"));
        entity.setMinimumQuality(QualityGrade.B);
        entity.setMinPrice(new BigDecimal("60.00"));
        entity.setMaxPrice(new BigDecimal("85.00"));
        entity.setLocation("Ahmedabad");
        entity.setStatus(RequirementStatus.DRAFT);

        when(requirementRepository.findById(created.id())).thenReturn(Optional.of(entity));

        assertThrows(ForbiddenException.class, () -> requirementService.getRequirement(created.id(), other));

        RequirementResponse published = requirementService.publishRequirement(created.id(), owner);
        assertEquals(RequirementStatus.ACTIVE, published.status());

        RequirementResponse closed = requirementService.closeRequirement(created.id(), owner);
        assertEquals(RequirementStatus.CLOSED, closed.status());

        assertThrows(ConflictException.class, () -> requirementService.updateRequirement(created.id(), owner, req));
    }

    @Test
    void rejectsInvertedPriceRange() {
        RequirementRequest bad = new RequirementRequest(
                MaterialCategory.PAPER, "Kraft Waste", MaterialUnit.TONNE,
                new BigDecimal("10.000"), QualityGrade.B,
                new BigDecimal("15000.00"), new BigDecimal("12000.00"),
                "Mumbai", null, null, null
        );
        assertThrows(BadRequestException.class, () -> requirementService.createDraft(owner, bad));
    }
}
