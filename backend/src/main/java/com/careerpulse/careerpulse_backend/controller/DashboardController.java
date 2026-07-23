package com.careerpulse.careerpulse_backend.controller;

import com.careerpulse.careerpulse_backend.dto.response.DashboardChartsResponse;
import com.careerpulse.careerpulse_backend.dto.response.DashboardSummaryResponse;
import com.careerpulse.careerpulse_backend.entity.User;
import com.careerpulse.careerpulse_backend.service.DashboardService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/dashboard")
@RequiredArgsConstructor
@Tag(name = "Dashboard", description = "Aggregate stats and chart data for the user's dashboard")
public class DashboardController {

    private final DashboardService dashboardService;

    @GetMapping("/summary")
    @Operation(summary = "Summary cards: total resumes, average/highest ATS score, recent analyses")
    public ResponseEntity<DashboardSummaryResponse> summary(@AuthenticationPrincipal User currentUser) {
        return ResponseEntity.ok(dashboardService.getSummary(currentUser));
    }

    @GetMapping("/charts")
    @Operation(summary = "Chart data: monthly analysis counts and skill distribution")
    public ResponseEntity<DashboardChartsResponse> charts(@AuthenticationPrincipal User currentUser) {
        return ResponseEntity.ok(dashboardService.getCharts(currentUser));
    }
}
