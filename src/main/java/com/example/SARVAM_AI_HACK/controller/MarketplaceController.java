package com.example.SARVAM_AI_HACK.controller;

import com.example.SARVAM_AI_HACK.dto.common.PageResponse;
import com.example.SARVAM_AI_HACK.dto.marketplace.ListingSummary;
import com.example.SARVAM_AI_HACK.entity.MaterialCategory;
import com.example.SARVAM_AI_HACK.entity.QualityGrade;
import com.example.SARVAM_AI_HACK.service.MarketplaceService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;

@RestController
@RequestMapping("/api/v1/marketplace")
@RequiredArgsConstructor
public class MarketplaceController {

    private final MarketplaceService marketplaceService;

    /**
     * Search active listings.
     * Price filters (minPrice, maxPrice) and minQuantity are inclusive.
     * minQuality returns listings at or above the requested grade (A >= B >= C).
     * sort allowlist: newest (default), price_asc, price_desc, quantity_desc.
     */
    @GetMapping
    public ResponseEntity<PageResponse<ListingSummary>> search(
            @RequestParam(required = false) String q,
            @RequestParam(required = false) MaterialCategory category,
            @RequestParam(required = false) BigDecimal minPrice,
            @RequestParam(required = false) BigDecimal maxPrice,
            @RequestParam(required = false) BigDecimal minQuantity,
            @RequestParam(required = false) QualityGrade minQuality,
            @RequestParam(required = false) String city,
            @RequestParam(defaultValue = "newest") String sort,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "12") int size
    ) {
        return ResponseEntity.ok(marketplaceService.searchActiveListings(
                q, category, minPrice, maxPrice, minQuantity, minQuality, city, sort, page, size
        ));
    }
}
