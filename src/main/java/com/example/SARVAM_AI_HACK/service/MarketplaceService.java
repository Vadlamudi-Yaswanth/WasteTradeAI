package com.example.SARVAM_AI_HACK.service;

import com.example.SARVAM_AI_HACK.dto.common.PageResponse;
import com.example.SARVAM_AI_HACK.dto.marketplace.ListingSummary;
import com.example.SARVAM_AI_HACK.entity.Business;
import com.example.SARVAM_AI_HACK.entity.Deal;
import com.example.SARVAM_AI_HACK.entity.DealStatus;
import com.example.SARVAM_AI_HACK.entity.ListingStatus;
import com.example.SARVAM_AI_HACK.entity.MaterialCategory;
import com.example.SARVAM_AI_HACK.entity.Offer;
import com.example.SARVAM_AI_HACK.entity.QualityGrade;
import com.example.SARVAM_AI_HACK.entity.WasteListing;
import com.example.SARVAM_AI_HACK.exception.BadRequestException;
import com.example.SARVAM_AI_HACK.repository.DealRepository;
import com.example.SARVAM_AI_HACK.repository.ListingRepository;
import jakarta.persistence.criteria.Expression;
import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.JoinType;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Subquery;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class MarketplaceService {

    public static final int DEFAULT_PAGE_SIZE = 12;
    public static final int MAX_PAGE_SIZE = 50;

    private final ListingRepository listingRepository;
    private final DealRepository dealRepository;

    @Transactional(readOnly = true)
    public PageResponse<ListingSummary> searchActiveListings(
            String query,
            MaterialCategory category,
            BigDecimal minPrice,
            BigDecimal maxPrice,
            BigDecimal minQuantity,
            QualityGrade minQuality,
            String city,
            String sort,
            int page,
            int size
    ) {
        validateFilters(minPrice, maxPrice, minQuantity);
        Sort resolvedSort = resolveSort(sort);
        Pageable pageable = PageRequest.of(
                Math.max(0, page),
                clampSize(size),
                resolvedSort
        );

        Specification<WasteListing> spec = buildSpecification(
                query, category, minPrice, maxPrice, minQuantity, minQuality, city
        );

        Page<WasteListing> result = listingRepository.findAll(spec, pageable);
        Map<UUID, BigDecimal> reservedByListing = loadReservedQuantities(result.getContent());

        return PageResponse.from(
                result,
                listing -> ListingSummary.from(
                        listing,
                        reservedByListing.getOrDefault(listing.getId(), BigDecimal.ZERO)
                )
        );
    }

    private void validateFilters(BigDecimal minPrice, BigDecimal maxPrice, BigDecimal minQuantity) {
        if (minPrice != null && minPrice.compareTo(BigDecimal.ZERO) < 0) {
            throw new BadRequestException("Minimum price cannot be negative.");
        }
        if (maxPrice != null && maxPrice.compareTo(BigDecimal.ZERO) < 0) {
            throw new BadRequestException("Maximum price cannot be negative.");
        }
        if (minPrice != null && maxPrice != null && minPrice.compareTo(maxPrice) > 0) {
            throw new BadRequestException("Minimum price cannot be greater than maximum price.");
        }
        if (minQuantity != null && minQuantity.compareTo(BigDecimal.ZERO) < 0) {
            throw new BadRequestException("Minimum quantity cannot be negative.");
        }
    }

    private Sort resolveSort(String sort) {
        String key = (sort == null || sort.isBlank())
                ? "newest"
                : sort.trim().toLowerCase(Locale.ROOT);
        return switch (key) {
            case "newest" -> Sort.by(Sort.Order.desc("createdAt"), Sort.Order.asc("id"));
            case "price_asc" -> Sort.by(Sort.Order.asc("pricePerUnit"), Sort.Order.asc("id"));
            case "price_desc" -> Sort.by(Sort.Order.desc("pricePerUnit"), Sort.Order.asc("id"));
            case "quantity_desc" -> Sort.by(Sort.Order.desc("remainingQuantity"), Sort.Order.asc("id"));
            default -> throw new BadRequestException(
                    "Invalid sort option. Allowed values: newest, price_asc, price_desc, quantity_desc."
            );
        };
    }

    private int clampSize(int size) {
        if (size <= 0) {
            return DEFAULT_PAGE_SIZE;
        }
        return Math.min(size, MAX_PAGE_SIZE);
    }

    private Specification<WasteListing> buildSpecification(
            String query,
            MaterialCategory category,
            BigDecimal minPrice,
            BigDecimal maxPrice,
            BigDecimal minQuantity,
            QualityGrade minQuality,
            String city
    ) {
        return (root, criteriaQuery, cb) -> {
            List<Predicate> predicates = new ArrayList<>();

            predicates.add(cb.equal(root.get("status"), ListingStatus.ACTIVE));

            if (query != null && !query.isBlank()) {
                String pattern = "%" + query.trim().toLowerCase(Locale.ROOT) + "%";
                predicates.add(cb.or(
                        cb.like(cb.lower(root.get("material")), pattern),
                        cb.like(cb.lower(root.get("description")), pattern)
                ));
            }

            if (category != null) {
                predicates.add(cb.equal(root.get("category"), category));
            }

            if (minPrice != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.get("pricePerUnit"), minPrice));
            }

            if (maxPrice != null) {
                predicates.add(cb.lessThanOrEqualTo(root.get("pricePerUnit"), maxPrice));
            }

            if (minQuantity != null) {
                Subquery<BigDecimal> reservedSubquery = criteriaQuery.subquery(BigDecimal.class);
                var dealRoot = reservedSubquery.from(Deal.class);
                Join<Deal, Offer> offerJoin = dealRoot.join("offer");
                reservedSubquery.select(cb.coalesce(cb.sum(offerJoin.get("quantity")), BigDecimal.ZERO));
                reservedSubquery.where(
                        cb.equal(offerJoin.get("listing").get("id"), root.get("id")),
                        cb.equal(dealRoot.get("status"), DealStatus.CONFIRMED)
                );
                Expression<BigDecimal> availableExpr = cb.diff(
                        root.get("remainingQuantity"),
                        reservedSubquery
                );
                predicates.add(cb.greaterThanOrEqualTo(availableExpr, minQuantity));
            }

            if (minQuality != null) {
                List<QualityGrade> acceptedGrades = Arrays.stream(QualityGrade.values())
                        .filter(grade -> grade.meetsMinimum(minQuality))
                        .toList();
                predicates.add(root.get("quality").in(acceptedGrades));
            }

            if (city != null && !city.isBlank()) {
                String pattern = "%" + city.trim().toLowerCase(Locale.ROOT) + "%";
                Join<WasteListing, Business> businessJoin = root.join("business", JoinType.INNER);
                predicates.add(cb.or(
                        cb.like(cb.lower(businessJoin.get("city")), pattern),
                        cb.like(cb.lower(root.get("location")), pattern)
                ));
            }

            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }

    private Map<UUID, BigDecimal> loadReservedQuantities(List<WasteListing> listings) {
        if (listings.isEmpty()) {
            return Map.of();
        }
        List<UUID> ids = listings.stream().map(WasteListing::getId).toList();
        List<DealRepository.ListingReservation> rows = dealRepository.sumConfirmedQuantitiesByListingIds(ids);
        Map<UUID, BigDecimal> reservedMap = new HashMap<>(rows.size());
        for (DealRepository.ListingReservation row : rows) {
            reservedMap.put(row.getListingId(), row.getReservedQuantity());
        }
        return reservedMap;
    }
}
