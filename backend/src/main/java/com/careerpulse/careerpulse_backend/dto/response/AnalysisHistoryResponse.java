package com.careerpulse.careerpulse_backend.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AnalysisHistoryResponse {

    private Long historyId;
    private Long analysisId;
    private Long resumeId;
    private String resumeName;
    private Integer atsScore;
    private LocalDateTime createdAt;
}
