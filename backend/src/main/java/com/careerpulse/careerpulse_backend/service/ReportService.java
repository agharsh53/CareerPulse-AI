package com.careerpulse.careerpulse_backend.service;

import com.careerpulse.careerpulse_backend.entity.User;

public interface ReportService {

    /**
     * Generates a PDF report for a previously run analysis.
     * @return the raw PDF bytes, plus a suggested filename
     */
    GeneratedReport generateReport(Long analysisId, User owner);

    record GeneratedReport(byte[] content, String fileName) {
    }
}
