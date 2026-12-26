package com.example.SARVAM_AI_HACK.controller;

import com.example.SARVAM_AI_HACK.dto.common.ConfirmRequest;
import com.example.SARVAM_AI_HACK.dto.common.PageResponse;
import com.example.SARVAM_AI_HACK.dto.listing.ImageResponse;
import com.example.SARVAM_AI_HACK.dto.listing.ListingRequest;
import com.example.SARVAM_AI_HACK.dto.listing.ListingResponse;
import com.example.SARVAM_AI_HACK.security.AuthenticatedUser;
import com.example.SARVAM_AI_HACK.service.ImageService;
import com.example.SARVAM_AI_HACK.service.ListingService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.time.Duration;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/listings")
@RequiredArgsConstructor
public class ListingController {

    private final ListingService listingService;

    @PostMapping
    public ResponseEntity<ListingResponse> createDraft(
            @AuthenticationPrincipal AuthenticatedUser principal,
            @Valid @RequestBody ListingRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(listingService.createDraft(principal, request));
    }

    @GetMapping("/mine")
    public ResponseEntity<PageResponse<ListingResponse>> getMyListings(
            @AuthenticationPrincipal AuthenticatedUser principal,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "12") int size
    ) {
        return ResponseEntity.ok(listingService.getMyListings(principal, page, size));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ListingResponse> getListing(
            @PathVariable UUID id,
            @AuthenticationPrincipal AuthenticatedUser principal
    ) {
        return ResponseEntity.ok(listingService.getListing(id, principal));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ListingResponse> updateListing(
            @PathVariable UUID id,
            @AuthenticationPrincipal AuthenticatedUser principal,
            @Valid @RequestBody ListingRequest request
    ) {
        return ResponseEntity.ok(listingService.updateListing(id, principal, request));
    }

    @PostMapping("/{id}/publish")
    public ResponseEntity<ListingResponse> publishListing(
            @PathVariable UUID id,
            @AuthenticationPrincipal AuthenticatedUser principal,
            @Valid @RequestBody ConfirmRequest request
    ) {
        return ResponseEntity.ok(listingService.publishListing(id, principal));
    }

    @PostMapping("/{id}/close")
    public ResponseEntity<ListingResponse> closeListing(
            @PathVariable UUID id,
            @AuthenticationPrincipal AuthenticatedUser principal
    ) {
        return ResponseEntity.ok(listingService.closeListing(id, principal));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteDraft(
            @PathVariable UUID id,
            @AuthenticationPrincipal AuthenticatedUser principal
    ) {
        listingService.deleteDraft(id, principal);
        return ResponseEntity.noContent().build();
    }

    @PostMapping(value = "/{id}/image", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ImageResponse> uploadImage(
            @PathVariable UUID id,
            @AuthenticationPrincipal AuthenticatedUser principal,
            @RequestPart("file") MultipartFile file
    ) {
        return ResponseEntity.ok(listingService.uploadImage(id, principal, file));
    }

    @GetMapping("/{id}/image")
    public ResponseEntity<byte[]> getImage(
            @PathVariable UUID id,
            @AuthenticationPrincipal AuthenticatedUser principal
    ) {
        ImageService.LoadedImage image = listingService.loadListingImage(id, principal);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(image.contentType()))
                .cacheControl(CacheControl.maxAge(Duration.ofMinutes(5)).cachePrivate())
                .body(image.bytes());
    }
}
