package com.careerpulse.careerpulse_backend.service;

import com.careerpulse.careerpulse_backend.dto.response.DashboardChartsResponse;
import com.careerpulse.careerpulse_backend.dto.response.DashboardSummaryResponse;
import com.careerpulse.careerpulse_backend.entity.User;

public interface DashboardService {

    DashboardSummaryResponse getSummary(User owner);

    DashboardChartsResponse getCharts(User owner);
}
