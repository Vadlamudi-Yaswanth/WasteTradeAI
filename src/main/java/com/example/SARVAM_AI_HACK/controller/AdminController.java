package com.example.SARVAM_AI_HACK.controller;

import com.example.SARVAM_AI_HACK.dto.admin.AccountStatusRequest;
import com.example.SARVAM_AI_HACK.dto.admin.PlatformStats;
import com.example.SARVAM_AI_HACK.dto.admin.RemovalRequest;
import com.example.SARVAM_AI_HACK.dto.common.PageResponse;
import com.example.SARVAM_AI_HACK.dto.listing.ListingResponse;
import com.example.SARVAM_AI_HACK.dto.user.UserResponse;
import com.example.SARVAM_AI_HACK.security.AuthenticatedUser;
import com.example.SARVAM_AI_HACK.service.AdminService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/admin")
@RequiredArgsConstructor
public class AdminController {

    private final AdminService adminService;

    @GetMapping("/users")
    public ResponseEntity<PageResponse<UserResponse>> listUsers(
            @AuthenticationPrincipal AuthenticatedUser principal,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "15") int size
    ) {
        return ResponseEntity.ok(adminService.listUsers(principal, page, size));
    }

    @PatchMapping("/users/{id}")
    public ResponseEntity<UserResponse> updateUserStatus(
            @PathVariable UUID id,
            @AuthenticationPrincipal AuthenticatedUser principal,
            @Valid @RequestBody AccountStatusRequest request
    ) {
        return ResponseEntity.ok(adminService.updateUserStatus(id, principal, request));
    }

    @GetMapping("/listings")
    public ResponseEntity<PageResponse<ListingResponse>> listListings(
            @AuthenticationPrincipal AuthenticatedUser principal,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "15") int size
    ) {
        return ResponseEntity.ok(adminService.listListings(principal, page, size));
    }

    @PostMapping("/listings/{id}/remove")
    public ResponseEntity<ListingResponse> removeListing(
            @PathVariable UUID id,
            @AuthenticationPrincipal AuthenticatedUser principal,
            @Valid @RequestBody RemovalRequest request
    ) {
        return ResponseEntity.ok(adminService.removeListing(id, principal, request));
    }

    @GetMapping("/stats")
    public ResponseEntity<PlatformStats> getPlatformStats(
            @AuthenticationPrincipal AuthenticatedUser principal
    ) {
        return ResponseEntity.ok(adminService.getPlatformStats(principal));
    }
}
