package com.example.SARVAM_AI_HACK.service;

import com.example.SARVAM_AI_HACK.dto.business.BusinessResponse;
import com.example.SARVAM_AI_HACK.dto.business.BusinessUpdate;
import com.example.SARVAM_AI_HACK.entity.Business;
import com.example.SARVAM_AI_HACK.exception.ForbiddenException;
import com.example.SARVAM_AI_HACK.exception.ResourceNotFoundException;
import com.example.SARVAM_AI_HACK.repository.BusinessRepository;
import com.example.SARVAM_AI_HACK.security.AuthenticatedUser;
import com.example.SARVAM_AI_HACK.validation.CoordinateValidator;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class BusinessService {

    private final BusinessRepository businessRepository;

    @Transactional(readOnly = true)
    public BusinessResponse getBusiness(UUID businessId) {
        Business business = businessRepository.findById(businessId)
                .orElseThrow(() -> new ResourceNotFoundException("Business profile not found."));
        return BusinessResponse.from(business);
    }

    @Transactional
    public BusinessResponse updateBusiness(
            UUID businessId,
            AuthenticatedUser principal,
            BusinessUpdate update
    ) {
        if (!principal.businessId().equals(businessId)) {
            throw new ForbiddenException("You can only edit your own business profile.");
        }

        CoordinateValidator.validatePair(update.latitude(), update.longitude());

        Business business = businessRepository.findById(businessId)
                .orElseThrow(() -> new ResourceNotFoundException("Business profile not found."));

        business.setName(update.name().trim());
        business.setAddress(update.address().trim());
        business.setCity(update.city().trim());
        business.setState(update.state().trim());
        business.setPostalCode(update.postalCode().trim());
        business.setLatitude(update.latitude());
        business.setLongitude(update.longitude());
        business = businessRepository.save(business);

        return BusinessResponse.from(business);
    }
}
