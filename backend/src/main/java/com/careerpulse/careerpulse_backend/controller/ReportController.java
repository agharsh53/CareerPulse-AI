package com.careerpulse.careerpulse_backend.controller;

import com.careerpulse.careerpulse_backend.entity.User;
import com.careerpulse.careerpulse_backend.service.ReportService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/reports")
@RequiredArgsConstructor
@Tag(name = "Reports", description = "PDF report generation for a saved analysis")
public class ReportController {

    private final ReportService reportService;

    @GetMapping("/{analysisId}")
    @Operation(summary = "Download a PDF report for an analysis")
    public ResponseEntity<byte[]> downloadReport(
            @PathVariable Long analysisId,
            @AuthenticationPrincipal User currentUser) {

        ReportService.GeneratedReport report = reportService.generateReport(analysisId, currentUser);

        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment().filename(report.fileName()).build().toString())
                .body(report.content());
    }
}
