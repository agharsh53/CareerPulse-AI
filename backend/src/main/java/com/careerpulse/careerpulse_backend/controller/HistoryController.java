package com.careerpulse.careerpulse_backend.controller;

import com.careerpulse.careerpulse_backend.dto.response.AnalysisHistoryResponse;
import com.careerpulse.careerpulse_backend.dto.response.PageResponse;
import com.careerpulse.careerpulse_backend.entity.User;
import com.careerpulse.careerpulse_backend.service.AnalysisHistoryService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;

@RestController
@RequestMapping("/api/history")
@RequiredArgsConstructor
@Tag(name = "Analysis History", description = "Filter, sort, search, and paginate past analyses")
public class HistoryController {

    private final AnalysisHistoryService analysisHistoryService;

    @GetMapping
    @Operation(summary = "List the current user's analysis history",
            description = "Supports filtering (search, minScore, maxScore, from, to), "
                    + "sorting (?sort=atsScore,desc), and pagination (?page=0&size=20)")
    public ResponseEntity<PageResponse<AnalysisHistoryResponse>> list(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) Integer minScore,
            @RequestParam(required = false) Integer maxScore,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime to,
            @PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable,
            @AuthenticationPrincipal User currentUser) {

        return ResponseEntity.ok(
                analysisHistoryService.list(currentUser, search, minScore, maxScore, from, to, pageable));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Delete a history entry")
    public ResponseEntity<Void> delete(
            @PathVariable Long id,
            @AuthenticationPrincipal User currentUser) {
        analysisHistoryService.delete(id, currentUser);
        return ResponseEntity.noContent().build();
    }
}
