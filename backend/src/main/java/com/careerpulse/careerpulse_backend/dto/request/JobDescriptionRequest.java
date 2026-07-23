    package com.careerpulse.careerpulse_backend.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class JobDescriptionRequest {

    @Size(max = 200, message = "Job title must be at most 200 characters")
    private String jobTitle;

    @NotBlank(message = "Job description text is required")
    @Size(min = 50, message = "Job description looks too short to match against — please paste the full listing")
    private String descriptionText;
}
