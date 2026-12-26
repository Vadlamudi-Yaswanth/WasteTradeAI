package com.example.SARVAM_AI_HACK.controller;

import com.example.SARVAM_AI_HACK.dto.common.PageResponse;
import com.example.SARVAM_AI_HACK.dto.deal.DealResponse;
import com.example.SARVAM_AI_HACK.dto.offer.CounterRequest;
import com.example.SARVAM_AI_HACK.dto.offer.OfferHistoryResponse;
import com.example.SARVAM_AI_HACK.dto.offer.OfferRequest;
import com.example.SARVAM_AI_HACK.dto.offer.OfferResponse;
import com.example.SARVAM_AI_HACK.security.AuthenticatedUser;
import com.example.SARVAM_AI_HACK.service.OfferService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/offers")
@RequiredArgsConstructor
public class OfferController {

    private final OfferService offerService;

    @PostMapping
    public ResponseEntity<OfferResponse> createOffer(
            @AuthenticationPrincipal AuthenticatedUser principal,
            @Valid @RequestBody OfferRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(offerService.createOffer(principal, request));
    }

    @GetMapping
    public ResponseEntity<PageResponse<OfferResponse>> listOffers(
            @AuthenticationPrincipal AuthenticatedUser principal,
            @RequestParam(defaultValue = "all") String direction,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "12") int size
    ) {
        return ResponseEntity.ok(offerService.listOffers(principal, direction, page, size));
    }

    @GetMapping("/{id}")
    public ResponseEntity<OfferHistoryResponse> getOfferHistory(
            @PathVariable UUID id,
            @AuthenticationPrincipal AuthenticatedUser principal
    ) {
        return ResponseEntity.ok(offerService.getOfferHistory(id, principal));
    }

    @PostMapping("/{id}/counter")
    public ResponseEntity<OfferResponse> counterOffer(
            @PathVariable UUID id,
            @AuthenticationPrincipal AuthenticatedUser principal,
            @Valid @RequestBody CounterRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(offerService.counterOffer(id, principal, request));
    }

    @PostMapping("/{id}/accept")
    public ResponseEntity<DealResponse> acceptOffer(
            @PathVariable UUID id,
            @AuthenticationPrincipal AuthenticatedUser principal
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(offerService.acceptOffer(id, principal));
    }

    @PostMapping("/{id}/reject")
    public ResponseEntity<OfferResponse> rejectOffer(
            @PathVariable UUID id,
            @AuthenticationPrincipal AuthenticatedUser principal
    ) {
        return ResponseEntity.ok(offerService.rejectOffer(id, principal));
    }

    @PostMapping("/{id}/withdraw")
    public ResponseEntity<OfferResponse> withdrawOffer(
            @PathVariable UUID id,
            @AuthenticationPrincipal AuthenticatedUser principal
    ) {
        return ResponseEntity.ok(offerService.withdrawOffer(id, principal));
    }
}
