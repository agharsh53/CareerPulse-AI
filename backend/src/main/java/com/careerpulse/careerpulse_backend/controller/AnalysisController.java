package com.careerpulse.careerpulse_backend.controller;

import com.careerpulse.careerpulse_backend.dto.request.JobDescriptionRequest;
import com.careerpulse.careerpulse_backend.dto.response.ResumeAnalysisResponse;
import com.careerpulse.careerpulse_backend.entity.User;
import com.careerpulse.careerpulse_backend.service.JobMatchService;
import com.careerpulse.careerpulse_backend.service.ResumeAnalysisService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/analysis")
@RequiredArgsConstructor
@Tag(name = "Resume Analysis", description = "AI-powered ATS scoring and suggestions (Google Gemini)")
public class AnalysisController {

    private final ResumeAnalysisService resumeAnalysisService;
    private final JobMatchService jobMatchService;

    @PostMapping("/{resumeId}")
    @Operation(summary = "Run AI analysis on a resume (parses it first if needed)")
    public ResponseEntity<ResumeAnalysisResponse> analyze(
            @PathVariable Long resumeId,
            @AuthenticationPrincipal User currentUser) {
        return ResponseEntity.status(HttpStatus.CREATED).body(resumeAnalysisService.analyze(resumeId, currentUser));
    }

    @PostMapping("/{resumeId}/match")
    @Operation(summary = "Match a resume against a job description")
    public ResponseEntity<ResumeAnalysisResponse> match(
            @PathVariable Long resumeId,
            @Valid @RequestBody JobDescriptionRequest request,
            @AuthenticationPrincipal User currentUser) {
        return ResponseEntity.status(HttpStatus.CREATED).body(jobMatchService.match(resumeId, request, currentUser));
    }

    @GetMapping("/{analysisId}")
    @Operation(summary = "Get a previously run analysis by its id")
    public ResponseEntity<ResumeAnalysisResponse> getById(
            @PathVariable Long analysisId,
            @AuthenticationPrincipal User currentUser) {
        return ResponseEntity.ok(resumeAnalysisService.getById(analysisId, currentUser));
    }

    @GetMapping("/resume/{resumeId}")
    @Operation(summary = "List all analyses run against a given resume")
    public ResponseEntity<List<ResumeAnalysisResponse>> listForResume(
            @PathVariable Long resumeId,
            @AuthenticationPrincipal User currentUser) {
        return ResponseEntity.ok(resumeAnalysisService.listForResume(resumeId, currentUser));
    }
}
