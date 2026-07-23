package com.careerpulse.careerpulse_backend.dto.response;

/**
 * One point on the dashboard's monthly analysis chart.
 * {@code month} is formatted "YYYY-MM" (e.g. "2026-07").
 */
public record MonthlyAnalysisCount(String month, long count) {
}
