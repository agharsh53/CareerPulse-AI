package com.careerpulse.careerpulse_backend.service;

import com.careerpulse.careerpulse_backend.dto.request.JobDescriptionRequest;
import com.careerpulse.careerpulse_backend.dto.response.ResumeAnalysisResponse;
import com.careerpulse.careerpulse_backend.entity.User;

public interface JobMatchService {

    /**
     * Runs AI-powered matching between a resume and a job description
     * (parsing the resume first if needed), persists both the job
     * description and the resulting analysis, and records history.
     */
    ResumeAnalysisResponse match(Long resumeId, JobDescriptionRequest request, User owner);
}
