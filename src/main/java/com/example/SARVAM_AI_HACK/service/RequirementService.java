package com.example.SARVAM_AI_HACK.service;

import com.example.SARVAM_AI_HACK.dto.common.PageResponse;
import com.example.SARVAM_AI_HACK.dto.requirement.RequirementRequest;
import com.example.SARVAM_AI_HACK.dto.requirement.RequirementResponse;
import com.example.SARVAM_AI_HACK.entity.Business;
import com.example.SARVAM_AI_HACK.entity.BuyerRequirement;
import com.example.SARVAM_AI_HACK.entity.RequirementStatus;
import com.example.SARVAM_AI_HACK.entity.User;
import com.example.SARVAM_AI_HACK.exception.BadRequestException;
import com.example.SARVAM_AI_HACK.exception.ConflictException;
import com.example.SARVAM_AI_HACK.exception.ForbiddenException;
import com.example.SARVAM_AI_HACK.exception.ResourceNotFoundException;
import com.example.SARVAM_AI_HACK.repository.BusinessRepository;
import com.example.SARVAM_AI_HACK.repository.RequirementRepository;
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

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class RequirementService {

    private static final int MAX_PAGE_SIZE = 50;

    private final RequirementRepository requirementRepository;
    private final BusinessRepository businessRepository;
    private final UserRepository userRepository;

    @Transactional
    public RequirementResponse createDraft(AuthenticatedUser principal, RequirementRequest request) {
        validatePricesAndCoords(request);

        Business business = businessRepository.findById(principal.businessId())
                .orElseThrow(() -> new ResourceNotFoundException("Business not found."));
        User user = userRepository.findById(principal.id())
                .orElseThrow(() -> new ResourceNotFoundException("User not found."));

        BuyerRequirement requirement = new BuyerRequirement();
        requirement.setBusiness(business);
        requirement.setCreatedBy(user);
        applyFields(requirement, request);
        requirement.setStatus(RequirementStatus.DRAFT);

        return RequirementResponse.from(requirementRepository.save(requirement));
    }

    @Transactional(readOnly = true)
    public PageResponse<RequirementResponse> getMyRequirements(
            AuthenticatedUser principal,
            int page,
            int size
    ) {
        Pageable pageable = PageRequest.of(
                Math.max(0, page),
                clampSize(size),
                Sort.by(Sort.Direction.DESC, "createdAt")
        );
        Page<BuyerRequirement> result = requirementRepository.findByBusinessId(principal.businessId(), pageable);
        return PageResponse.from(result, RequirementResponse::from);
    }

    @Transactional(readOnly = true)
    public RequirementResponse getRequirement(UUID id, AuthenticatedUser principal) {
        return RequirementResponse.from(findOwnedRequirement(id, principal));
    }

    @Transactional
    public RequirementResponse updateRequirement(
            UUID id,
            AuthenticatedUser principal,
            RequirementRequest request
    ) {
        BuyerRequirement requirement = findOwnedRequirement(id, principal);
        if (requirement.getStatus() == RequirementStatus.CLOSED) {
            throw new ConflictException("Closed requirements cannot be edited.");
        }
        validatePricesAndCoords(request);
        applyFields(requirement, request);
        return RequirementResponse.from(requirementRepository.save(requirement));
    }

    @Transactional
    public RequirementResponse publishRequirement(UUID id, AuthenticatedUser principal) {
        BuyerRequirement requirement = findOwnedRequirement(id, principal);
        if (requirement.getStatus() != RequirementStatus.DRAFT) {
            throw new ConflictException("Only draft requirements can be published.");
        }
        requirement.setStatus(RequirementStatus.ACTIVE);
        return RequirementResponse.from(requirementRepository.save(requirement));
    }

    @Transactional
    public RequirementResponse closeRequirement(UUID id, AuthenticatedUser principal) {
        BuyerRequirement requirement = findOwnedRequirement(id, principal);
        if (requirement.getStatus() == RequirementStatus.CLOSED) {
            throw new ConflictException("This requirement is already closed.");
        }
        requirement.setStatus(RequirementStatus.CLOSED);
        return RequirementResponse.from(requirementRepository.save(requirement));
    }

    private void validatePricesAndCoords(RequirementRequest request) {
        if (request.maxPrice().compareTo(request.minPrice()) < 0) {
            throw new BadRequestException("Maximum price must be greater than or equal to minimum price.");
        }
        CoordinateValidator.validatePair(request.latitude(), request.longitude());
    }

    private void applyFields(BuyerRequirement requirement, RequirementRequest request) {
        requirement.setCategory(request.category());
        requirement.setMaterial(request.material().trim());
        requirement.setUnit(request.unit());
        requirement.setQuantity(request.quantity());
        requirement.setMinimumQuality(request.minimumQuality());
        requirement.setMinPrice(request.minPrice());
        requirement.setMaxPrice(request.maxPrice());
        requirement.setLocation(request.location().trim());
        requirement.setLatitude(request.latitude());
        requirement.setLongitude(request.longitude());
        String desc = request.description();
        requirement.setDescription(desc == null || desc.trim().isEmpty() ? null : desc.trim());
    }

    private BuyerRequirement findOwnedRequirement(UUID id, AuthenticatedUser principal) {
        BuyerRequirement requirement = requirementRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Requirement not found."));
        if (!requirement.getBusiness().getId().equals(principal.businessId())) {
            throw new ForbiddenException("You do not have permission to access this requirement.");
        }
        return requirement;
    }

    private int clampSize(int size) {
        if (size <= 0) return 12;
        return Math.min(size, MAX_PAGE_SIZE);
    }
}
