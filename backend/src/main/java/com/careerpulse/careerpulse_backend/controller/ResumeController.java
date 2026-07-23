package com.careerpulse.careerpulse_backend.controller;

import com.careerpulse.careerpulse_backend.dto.response.ResumeResponse;
import com.careerpulse.careerpulse_backend.entity.User;
import com.careerpulse.careerpulse_backend.service.ResumeService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@RestController
@RequestMapping("/api/resumes")
@RequiredArgsConstructor
@Tag(name = "Resumes", description = "Resume upload, listing, and deletion")
public class ResumeController {

    private final ResumeService resumeService;

    @PostMapping(value = "/upload", consumes = "multipart/form-data")
    @Operation(summary = "Upload a resume (PDF or DOCX)")
    public ResponseEntity<ResumeResponse> upload(
            @RequestParam("file") MultipartFile file,
            @AuthenticationPrincipal User currentUser) {
        return ResponseEntity.status(HttpStatus.CREATED).body(resumeService.upload(file, currentUser));
    }

    @GetMapping
    @Operation(summary = "List the current user's resumes")
    public ResponseEntity<List<ResumeResponse>> list(@AuthenticationPrincipal User currentUser) {
        return ResponseEntity.ok(resumeService.listForUser(currentUser));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get a single resume's metadata")
    public ResponseEntity<ResumeResponse> get(
            @PathVariable Long id,
            @AuthenticationPrincipal User currentUser) {
        return ResponseEntity.ok(resumeService.getForUser(id, currentUser));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Delete a resume")
    public ResponseEntity<Void> delete(
            @PathVariable Long id,
            @AuthenticationPrincipal User currentUser) {
        resumeService.deleteForUser(id, currentUser);
        return ResponseEntity.noContent().build();
    }
}
