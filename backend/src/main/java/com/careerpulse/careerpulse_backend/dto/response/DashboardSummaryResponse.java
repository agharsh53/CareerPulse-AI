package com.careerpulse.careerpulse_backend.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DashboardSummaryResponse {

    private long totalResumes;

    /** Null if the user has no analyses yet. */
    private Double averageAtsScore;

    /** Null if the user has no analyses yet. */
    private Integer highestAtsScore;

    private List<AnalysisHistoryResponse> recentAnalyses;
}
