package com.example.SARVAM_AI_HACK.repository;

import com.example.SARVAM_AI_HACK.entity.Offer;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface OfferRepository extends JpaRepository<Offer, UUID> {
    boolean existsByListingId(UUID listingId);

    boolean existsByPreviousOfferId(UUID previousOfferId);

    @EntityGraph(attributePaths = {
            "listing",
            "listing.business",
            "buyerBusiness",
            "createdBy",
            "createdBy.business",
            "requirement",
            "previousOffer"
    })
    @Query("SELECT o FROM Offer o WHERE o.id = :id")
    Optional<Offer> findDetailedById(@Param("id") UUID id);

    @EntityGraph(attributePaths = {
            "listing",
            "listing.business",
            "buyerBusiness",
            "createdBy",
            "createdBy.business",
            "requirement",
            "previousOffer"
    })
    Optional<Offer> findByPreviousOfferId(UUID previousOfferId);

    @EntityGraph(attributePaths = {
            "listing",
            "listing.business",
            "buyerBusiness",
            "createdBy",
            "createdBy.business",
            "requirement",
            "previousOffer"
    })
    @Query("""
            SELECT o FROM Offer o
            WHERE o.buyerBusiness.id = :businessId
               OR o.listing.business.id = :businessId
            """)
    Page<Offer> findByParticipantBusinessId(@Param("businessId") UUID businessId, Pageable pageable);

    @EntityGraph(attributePaths = {
            "listing",
            "listing.business",
            "buyerBusiness",
            "createdBy",
            "createdBy.business",
            "requirement",
            "previousOffer"
    })
    @Query("""
            SELECT o FROM Offer o
            WHERE (o.buyerBusiness.id = :businessId OR o.listing.business.id = :businessId)
              AND o.createdBy.business.id = :businessId
            """)
    Page<Offer> findSentByBusinessId(@Param("businessId") UUID businessId, Pageable pageable);

    @EntityGraph(attributePaths = {
            "listing",
            "listing.business",
            "buyerBusiness",
            "createdBy",
            "createdBy.business",
            "requirement",
            "previousOffer"
    })
    @Query("""
            SELECT o FROM Offer o
            WHERE (o.buyerBusiness.id = :businessId OR o.listing.business.id = :businessId)
              AND o.createdBy.business.id <> :businessId
            """)
    Page<Offer> findReceivedByBusinessId(@Param("businessId") UUID businessId, Pageable pageable);

    @Query("""
            SELECT COUNT(o) FROM Offer o
            WHERE o.listing.business.id = :businessId
              AND o.createdBy.business.id <> :businessId
              AND o.status = com.example.SARVAM_AI_HACK.entity.OfferStatus.PENDING
            """)
    long countReceivedPendingForSupplier(@Param("businessId") UUID businessId);

    @EntityGraph(attributePaths = {
            "listing",
            "listing.business",
            "buyerBusiness",
            "createdBy",
            "createdBy.business",
            "requirement",
            "previousOffer"
    })
    @Query("""
            SELECT o FROM Offer o
            WHERE o.listing.business.id = :businessId
              AND o.createdBy.business.id <> :businessId
              AND o.status = com.example.SARVAM_AI_HACK.entity.OfferStatus.PENDING
            ORDER BY o.createdAt DESC, o.id ASC
            """)
    List<Offer> findRecentReceivedPendingForSupplier(@Param("businessId") UUID businessId, Pageable pageable);

    @Query("""
            SELECT COUNT(o) FROM Offer o
            WHERE o.buyerBusiness.id = :businessId
              AND o.createdBy.business.id <> :businessId
              AND o.status = com.example.SARVAM_AI_HACK.entity.OfferStatus.PENDING
            """)
    long countReceivedPendingForBuyer(@Param("businessId") UUID businessId);

    @EntityGraph(attributePaths = {
            "listing",
            "listing.business",
            "buyerBusiness",
            "createdBy",
            "createdBy.business",
            "requirement",
            "previousOffer"
    })
    @Query("""
            SELECT o FROM Offer o
            WHERE o.buyerBusiness.id = :businessId
              AND o.createdBy.business.id <> :businessId
              AND o.status = com.example.SARVAM_AI_HACK.entity.OfferStatus.PENDING
            ORDER BY o.createdAt DESC, o.id ASC
            """)
    List<Offer> findRecentReceivedPendingForBuyer(@Param("businessId") UUID businessId, Pageable pageable);
}
