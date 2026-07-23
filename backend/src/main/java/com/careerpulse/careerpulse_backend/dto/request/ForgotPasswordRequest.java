package com.careerpulse.careerpulse_backend.dto.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * Structure only for this phase — the email-sending / reset-token flow
 * is intentionally not implemented yet (Phase 4 scope explicitly limits
 * this endpoint to "structure only").
 */
@Data
public class ForgotPasswordRequest {

    @NotBlank(message = "Email is required")
    @Email(message = "Email must be valid")
    private String email;
}
