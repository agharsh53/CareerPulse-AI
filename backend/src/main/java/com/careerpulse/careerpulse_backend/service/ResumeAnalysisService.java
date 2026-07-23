package com.careerpulse.careerpulse_backend.service;

import com.careerpulse.careerpulse_backend.dto.response.ResumeAnalysisResponse;
import com.careerpulse.careerpulse_backend.entity.User;

import java.util.List;

public interface ResumeAnalysisService {

    /**
     * Runs AI analysis on a resume (parsing it first if it hasn't been
     * parsed yet) and persists the result.
     */
    ResumeAnalysisResponse analyze(Long resumeId, User owner);

    ResumeAnalysisResponse getById(Long analysisId, User owner);

    List<ResumeAnalysisResponse> listForResume(Long resumeId, User owner);
}
