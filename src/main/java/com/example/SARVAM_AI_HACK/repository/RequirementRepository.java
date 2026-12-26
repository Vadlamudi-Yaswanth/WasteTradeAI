package com.example.SARVAM_AI_HACK.repository;

import com.example.SARVAM_AI_HACK.entity.BuyerRequirement;
import com.example.SARVAM_AI_HACK.entity.RequirementStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface RequirementRepository extends JpaRepository<BuyerRequirement, UUID> {
    Page<BuyerRequirement> findByBusinessId(UUID businessId, Pageable pageable);

    @EntityGraph(attributePaths = "business")
    Optional<BuyerRequirement> findWithBusinessById(UUID id);

    long countByBusinessIdAndStatus(UUID businessId, RequirementStatus status);

    long countByStatus(RequirementStatus status);

    @EntityGraph(attributePaths = "business")
    List<BuyerRequirement> findByBusinessIdAndStatus(UUID businessId, RequirementStatus status);
}
