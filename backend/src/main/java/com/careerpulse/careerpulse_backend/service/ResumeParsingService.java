package com.careerpulse.careerpulse_backend.service;

import com.careerpulse.careerpulse_backend.dto.response.ParsedResumeResponse;
import com.careerpulse.careerpulse_backend.entity.User;

public interface ResumeParsingService {

    /**
     * Extracts raw text from the resume's stored file (if not already
     * extracted), persists it on the {@code Resume} entity, and returns
     * a structured breakdown of it.
     */
    ParsedResumeResponse parse(Long resumeId, User owner);
}
