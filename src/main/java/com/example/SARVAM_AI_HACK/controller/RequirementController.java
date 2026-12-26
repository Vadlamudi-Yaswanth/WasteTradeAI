package com.example.SARVAM_AI_HACK.controller;

import com.example.SARVAM_AI_HACK.dto.common.ConfirmRequest;
import com.example.SARVAM_AI_HACK.dto.common.PageResponse;
import com.example.SARVAM_AI_HACK.dto.requirement.RequirementRequest;
import com.example.SARVAM_AI_HACK.dto.requirement.RequirementResponse;
import com.example.SARVAM_AI_HACK.security.AuthenticatedUser;
import com.example.SARVAM_AI_HACK.service.RequirementService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/requirements")
@RequiredArgsConstructor
public class RequirementController {

    private final RequirementService requirementService;

    @PostMapping
    public ResponseEntity<RequirementResponse> createDraft(
            @AuthenticationPrincipal AuthenticatedUser principal,
            @Valid @RequestBody RequirementRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(requirementService.createDraft(principal, request));
    }

    @GetMapping
    public ResponseEntity<PageResponse<RequirementResponse>> getMyRequirements(
            @AuthenticationPrincipal AuthenticatedUser principal,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "12") int size
    ) {
        return ResponseEntity.ok(requirementService.getMyRequirements(principal, page, size));
    }

    @GetMapping("/{id}")
    public ResponseEntity<RequirementResponse> getRequirement(
            @PathVariable UUID id,
            @AuthenticationPrincipal AuthenticatedUser principal
    ) {
        return ResponseEntity.ok(requirementService.getRequirement(id, principal));
    }

    @PutMapping("/{id}")
    public ResponseEntity<RequirementResponse> updateRequirement(
            @PathVariable UUID id,
            @AuthenticationPrincipal AuthenticatedUser principal,
            @Valid @RequestBody RequirementRequest request
    ) {
        return ResponseEntity.ok(requirementService.updateRequirement(id, principal, request));
    }

    @PostMapping("/{id}/publish")
    public ResponseEntity<RequirementResponse> publishRequirement(
            @PathVariable UUID id,
            @AuthenticationPrincipal AuthenticatedUser principal,
            @Valid @RequestBody ConfirmRequest request
    ) {
        return ResponseEntity.ok(requirementService.publishRequirement(id, principal));
    }

    @PostMapping("/{id}/close")
    public ResponseEntity<RequirementResponse> closeRequirement(
            @PathVariable UUID id,
            @AuthenticationPrincipal AuthenticatedUser principal
    ) {
        return ResponseEntity.ok(requirementService.closeRequirement(id, principal));
    }
}
