package com.example.SARVAM_AI_HACK.repository;

import com.example.SARVAM_AI_HACK.entity.ListingStatus;
import com.example.SARVAM_AI_HACK.entity.MaterialCategory;
import com.example.SARVAM_AI_HACK.entity.WasteListing;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ListingRepository extends JpaRepository<WasteListing, UUID>, JpaSpecificationExecutor<WasteListing> {
    Page<WasteListing> findByBusinessId(UUID businessId, Pageable pageable);

    @Override
    @EntityGraph(attributePaths = "business")
    Page<WasteListing> findAll(Specification<WasteListing> spec, Pageable pageable);

    @Override
    @EntityGraph(attributePaths = {"business", "createdBy"})
    Page<WasteListing> findAll(Pageable pageable);

    long countByStatus(ListingStatus status);

    @EntityGraph(attributePaths = "business")
    List<WasteListing> findByStatusAndCategoryAndBusinessIdNot(
            ListingStatus status,
            MaterialCategory category,
            UUID excludedBusinessId
    );

    long countByBusinessId(UUID businessId);

    long countByBusinessIdAndStatus(UUID businessId, ListingStatus status);

    @EntityGraph(attributePaths = "business")
    List<WasteListing> findByBusinessIdAndStatusIn(UUID businessId, List<ListingStatus> statuses);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT l FROM WasteListing l JOIN FETCH l.business WHERE l.id = :id")
    Optional<WasteListing> findByIdForUpdate(@Param("id") UUID id);
}
