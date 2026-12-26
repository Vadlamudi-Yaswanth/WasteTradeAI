package com.example.SARVAM_AI_HACK.service;

import com.example.SARVAM_AI_HACK.dto.common.PageResponse;
import com.example.SARVAM_AI_HACK.dto.marketplace.ListingSummary;
import com.example.SARVAM_AI_HACK.dto.match.MatchResponse;
import com.example.SARVAM_AI_HACK.dto.match.MatchResponse.ScoreFactor;
import com.example.SARVAM_AI_HACK.entity.Business;
import com.example.SARVAM_AI_HACK.entity.BuyerRequirement;
import com.example.SARVAM_AI_HACK.entity.ListingStatus;
import com.example.SARVAM_AI_HACK.entity.MaterialUnit;
import com.example.SARVAM_AI_HACK.entity.WasteListing;
import com.example.SARVAM_AI_HACK.exception.ForbiddenException;
import com.example.SARVAM_AI_HACK.exception.ResourceNotFoundException;
import com.example.SARVAM_AI_HACK.repository.DealRepository;
import com.example.SARVAM_AI_HACK.repository.ListingRepository;
import com.example.SARVAM_AI_HACK.repository.RequirementRepository;
import com.example.SARVAM_AI_HACK.security.AuthenticatedUser;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class MatchingService {

    public static final int DEFAULT_PAGE_SIZE = 12;
    public static final int MAX_PAGE_SIZE = 50;

    static final int MATERIAL_MAX = 30;
    static final int CATEGORY_MAX = 15;
    static final int QUANTITY_MAX = 20;
    static final int QUALITY_MAX = 15;
    static final int QUALITY_EQUAL = 10;
    static final int PRICE_MAX = 15;
    static final int PRICE_BELOW_MIN = 8;
    static final int PRICE_ABOVE_MAX = 0;
    static final int DISTANCE_MAX = 5;
    static final int DISTANCE_NEAR = 5;
    static final int DISTANCE_MEDIUM = 3;
    static final int DISTANCE_FAR = 1;

    private static final BigDecimal KG_PER_TONNE = new BigDecimal("1000");
    private static final double EARTH_RADIUS_KM = 6371.0;

    private final RequirementRepository requirementRepository;
    private final ListingRepository listingRepository;
    private final DealRepository dealRepository;

    @Transactional(readOnly = true)
    public PageResponse<MatchResponse> findMatches(
            UUID requirementId,
            AuthenticatedUser principal,
            int page,
            int size
    ) {
        BuyerRequirement requirement = requirementRepository.findWithBusinessById(requirementId)
                .orElseThrow(() -> new ResourceNotFoundException("Requirement not found."));

        if (!requirement.getBusiness().getId().equals(principal.businessId())) {
            throw new ForbiddenException("You do not have permission to view matches for this requirement.");
        }

        List<WasteListing> candidates = listingRepository.findByStatusAndCategoryAndBusinessIdNot(
                ListingStatus.ACTIVE,
                requirement.getCategory(),
                requirement.getBusiness().getId()
        );

        Map<UUID, BigDecimal> reservedByListing = loadReservedQuantities(candidates);
        String normalizedReqMaterial = normalizeMaterial(requirement.getMaterial());
        Coords reqCoords = resolveCoords(
                requirement.getLatitude(),
                requirement.getLongitude(),
                requirement.getBusiness()
        );

        List<ScoredMatch> scored = new ArrayList<>();
        for (WasteListing listing : candidates) {
            if (!normalizeMaterial(listing.getMaterial()).equals(normalizedReqMaterial)) {
                continue;
            }
            if (!areUnitsCompatible(listing.getUnit(), requirement.getUnit())) {
                continue;
            }
            if (!listing.getQuality().meetsMinimum(requirement.getMinimumQuality())) {
                continue;
            }

            BigDecimal reserved = reservedByListing.getOrDefault(listing.getId(), BigDecimal.ZERO);
            BigDecimal available = listing.getRemainingQuantity()
                    .subtract(reserved)
                    .max(BigDecimal.ZERO);

            BigDecimal availableInReqUnit = convertQuantity(available, listing.getUnit(), requirement.getUnit());
            if (availableInReqUnit.compareTo(requirement.getQuantity()) < 0) {
                continue;
            }

            BigDecimal priceInReqUnit = convertUnitPrice(listing.getPricePerUnit(), listing.getUnit(), requirement.getUnit());
            Coords listingCoords = resolveCoords(
                    listing.getLatitude(),
                    listing.getLongitude(),
                    listing.getBusiness()
            );

            MatchResponse match = scoreListing(listing, reserved, requirement, priceInReqUnit, reqCoords, listingCoords);
            scored.add(new ScoredMatch(match, priceInReqUnit, listing.getId()));
        }

        scored.sort(
                Comparator.comparingInt((ScoredMatch m) -> m.response().score()).reversed()
                        .thenComparing(ScoredMatch::comparableUnitPrice)
                        .thenComparing(ScoredMatch::listingId)
        );

        int safePage = Math.max(0, page);
        int safeSize = clampSize(size);
        int total = scored.size();
        int fromIndex = Math.min(safePage * safeSize, total);
        int toIndex = Math.min(fromIndex + safeSize, total);

        List<MatchResponse> items = scored.subList(fromIndex, toIndex).stream()
                .map(ScoredMatch::response)
                .toList();

        return new PageResponse<>(items, safePage, safeSize, total);
    }

    private MatchResponse scoreListing(
            WasteListing listing,
            BigDecimal reserved,
            BuyerRequirement requirement,
            BigDecimal comparableUnitPrice,
            Coords reqCoords,
            Coords listingCoords
    ) {
        List<ScoreFactor> factors = new ArrayList<>(6);

        factors.add(new ScoreFactor(
                "material",
                "Material",
                MATERIAL_MAX,
                MATERIAL_MAX,
                true,
                "Matches " + requirement.getMaterial()
        ));
        factors.add(new ScoreFactor(
                "category",
                "Category",
                CATEGORY_MAX,
                CATEGORY_MAX,
                true,
                "Matches " + requirement.getCategory()
        ));
        factors.add(new ScoreFactor(
                "quantity",
                "Quantity",
                QUANTITY_MAX,
                QUANTITY_MAX,
                true,
                "Sufficient available supply"
        ));

        boolean qualityAbove = listing.getQuality().getRank() > requirement.getMinimumQuality().getRank();
        int qualityPoints = qualityAbove ? QUALITY_MAX : QUALITY_EQUAL;
        factors.add(new ScoreFactor(
                "quality",
                "Quality",
                qualityPoints,
                QUALITY_MAX,
                true,
                qualityAbove
                        ? "Grade " + listing.getQuality() + " exceeds minimum Grade " + requirement.getMinimumQuality()
                        : "Grade " + listing.getQuality() + " meets minimum requirement"
        ));

        int pricePoints;
        String priceDetail;
        if (comparableUnitPrice.compareTo(requirement.getMinPrice()) < 0) {
            pricePoints = PRICE_BELOW_MIN;
            priceDetail = "Below requested minimum price";
        } else if (comparableUnitPrice.compareTo(requirement.getMaxPrice()) <= 0) {
            pricePoints = PRICE_MAX;
            priceDetail = "Within your budget range";
        } else {
            pricePoints = PRICE_ABOVE_MAX;
            priceDetail = "Outside budget";
        }
        factors.add(new ScoreFactor(
                "price",
                "Price",
                pricePoints,
                PRICE_MAX,
                true,
                priceDetail
        ));

        int rawScore = MATERIAL_MAX + CATEGORY_MAX + QUANTITY_MAX + qualityPoints + pricePoints;
        int denominator = MATERIAL_MAX + CATEGORY_MAX + QUANTITY_MAX + QUALITY_MAX + PRICE_MAX;
        boolean distanceKnown = reqCoords != null && listingCoords != null;
        String distanceKmStr = null;

        if (distanceKnown) {
            double km = haversineKm(reqCoords.lat(), reqCoords.lon(), listingCoords.lat(), listingCoords.lon());
            distanceKmStr = BigDecimal.valueOf(km).setScale(1, RoundingMode.HALF_UP).toPlainString();
            int distancePoints;
            String distanceDetail;
            if (km <= 50.0) {
                distancePoints = DISTANCE_NEAR;
                distanceDetail = distanceKmStr + " km away (within 50 km)";
            } else if (km <= 200.0) {
                distancePoints = DISTANCE_MEDIUM;
                distanceDetail = distanceKmStr + " km away (within 200 km)";
            } else {
                distancePoints = DISTANCE_FAR;
                distanceDetail = distanceKmStr + " km away (beyond 200 km)";
            }
            rawScore += distancePoints;
            denominator += DISTANCE_MAX;
            factors.add(new ScoreFactor(
                    "distance",
                    "Distance",
                    distancePoints,
                    DISTANCE_MAX,
                    true,
                    distanceDetail
            ));
        } else {
            factors.add(new ScoreFactor(
                    "distance",
                    "Distance",
                    0,
                    DISTANCE_MAX,
                    false,
                    "Distance unknown"
            ));
        }

        int normalizedScore = BigDecimal.valueOf(rawScore)
                .multiply(BigDecimal.valueOf(100))
                .divide(BigDecimal.valueOf(denominator), 0, RoundingMode.HALF_UP)
                .intValue();

        ListingSummary summary = ListingSummary.from(listing, reserved);
        return new MatchResponse(summary, normalizedScore, distanceKmStr, distanceKnown, factors);
    }

    static String normalizeMaterial(String material) {
        if (material == null) {
            return "";
        }
        return material.trim().toLowerCase(Locale.ROOT).replaceAll("\\s+", " ");
    }

    static boolean areUnitsCompatible(MaterialUnit listingUnit, MaterialUnit reqUnit) {
        if (listingUnit == reqUnit) {
            return true;
        }
        return isMassUnit(listingUnit) && isMassUnit(reqUnit);
    }

    private static boolean isMassUnit(MaterialUnit unit) {
        return unit == MaterialUnit.KG || unit == MaterialUnit.TONNE;
    }

    static BigDecimal convertQuantity(BigDecimal qty, MaterialUnit from, MaterialUnit to) {
        if (from == to) {
            return qty;
        }
        if (from == MaterialUnit.TONNE && to == MaterialUnit.KG) {
            return qty.multiply(KG_PER_TONNE);
        }
        if (from == MaterialUnit.KG && to == MaterialUnit.TONNE) {
            return qty.divide(KG_PER_TONNE, 6, RoundingMode.HALF_UP);
        }
        throw new IllegalArgumentException("Incompatible units: " + from + " to " + to);
    }

    static BigDecimal convertUnitPrice(BigDecimal price, MaterialUnit from, MaterialUnit to) {
        if (from == to) {
            return price;
        }
        if (from == MaterialUnit.TONNE && to == MaterialUnit.KG) {
            return price.divide(KG_PER_TONNE, 6, RoundingMode.HALF_UP);
        }
        if (from == MaterialUnit.KG && to == MaterialUnit.TONNE) {
            return price.multiply(KG_PER_TONNE);
        }
        throw new IllegalArgumentException("Incompatible units: " + from + " to " + to);
    }

    static double haversineKm(double lat1, double lon1, double lat2, double lon2) {
        double dLat = Math.toRadians(lat2 - lat1);
        double dLon = Math.toRadians(lon2 - lon1);
        double rLat1 = Math.toRadians(lat1);
        double rLat2 = Math.toRadians(lat2);
        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                + Math.cos(rLat1) * Math.cos(rLat2) * Math.sin(dLon / 2) * Math.sin(dLon / 2);
        double c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
        return EARTH_RADIUS_KM * c;
    }

    private Coords resolveCoords(BigDecimal lat, BigDecimal lon, Business business) {
        if (lat != null && lon != null) {
            return new Coords(lat.doubleValue(), lon.doubleValue());
        }
        if (business != null && business.getLatitude() != null && business.getLongitude() != null) {
            return new Coords(business.getLatitude().doubleValue(), business.getLongitude().doubleValue());
        }
        return null;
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

    private record Coords(double lat, double lon) {
    }

    private record ScoredMatch(MatchResponse response, BigDecimal comparableUnitPrice, UUID listingId) {
    }
}
