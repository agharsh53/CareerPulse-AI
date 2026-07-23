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
public class DashboardChartsResponse {

    private List<MonthlyAnalysisCount> monthlyAnalysisChart;
    private List<SkillCount> skillDistribution;
}
