package com.example.SARVAM_AI_HACK.controller;

import com.example.SARVAM_AI_HACK.dto.dashboard.DashboardResponse;
import com.example.SARVAM_AI_HACK.security.AuthenticatedUser;
import com.example.SARVAM_AI_HACK.service.DashboardService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/dashboard")
@RequiredArgsConstructor
public class DashboardController {

    private final DashboardService dashboardService;

    @GetMapping
    public ResponseEntity<DashboardResponse> getDashboard(
            @AuthenticationPrincipal AuthenticatedUser principal
    ) {
        return ResponseEntity.ok(dashboardService.getDashboard(principal));
    }
}
