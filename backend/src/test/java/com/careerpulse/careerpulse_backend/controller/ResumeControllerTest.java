package com.careerpulse.careerpulse_backend.controller;

import com.careerpulse.careerpulse_backend.dto.response.ResumeResponse;
import com.careerpulse.careerpulse_backend.entity.Role;
import com.careerpulse.careerpulse_backend.entity.User;
import com.careerpulse.careerpulse_backend.exception.InvalidFileException;
import com.careerpulse.careerpulse_backend.exception.ResumeNotFoundException;
import com.careerpulse.careerpulse_backend.security.JwtFilter;
import com.careerpulse.careerpulse_backend.security.JwtUtil;
import com.careerpulse.careerpulse_backend.service.ResumeService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Security filters are disabled here too (see AuthControllerTest for
 * why) — but `/api/resumes/**` endpoints DO require an authenticated
 * principal for @AuthenticationPrincipal to resolve. Spring Security
 * Test's `authentication(...)` request post-processor injects one
 * directly into the SecurityContext for the duration of each request,
 * without needing the real JwtFilter to run. Whether an unauthenticated
 * request actually gets rejected (401) is a job for the real filter
 * chain, which is what SecurityIntegrationTest exercises instead — this
 * class assumes a resolved principal and tests the controller's request/
 * response handling on top of that.
 */
@WebMvcTest(ResumeController.class)
@AutoConfigureMockMvc(addFilters = false)
class ResumeControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private ResumeService resumeService;

    @MockBean
    private JwtFilter jwtFilter;

    @MockBean
    private JwtUtil jwtUtil;

    @MockBean
    private UserDetailsService userDetailsService;

    private static final User CURRENT_USER = User.builder()
            .id(1L).name("Ada Lovelace").email("ada@example.com").role(Role.USER).build();

    private Authentication asCurrentUser() {
        return new UsernamePasswordAuthenticationToken(
                CURRENT_USER, null, List.of(new SimpleGrantedAuthority("ROLE_USER")));
    }

    @BeforeEach
    void setUpSecurityContext() {
        SecurityContextHolder.getContext().setAuthentication(asCurrentUser());
    }

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void upload_returns201WithResumeMetadata() throws Exception {
        MockMultipartFile file = new MockMultipartFile("file", "resume.pdf", "application/pdf", "content".getBytes());
        ResumeResponse response = ResumeResponse.builder()
                .id(1L).fileName("resume.pdf").fileType("PDF").fileSizeKb(12)
                .uploadedAt(LocalDateTime.now()).build();

        when(resumeService.upload(any(), eq(CURRENT_USER))).thenReturn(response);

        mockMvc.perform(multipart("/api/resumes/upload").file(file))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.fileName").value("resume.pdf"))
                .andExpect(jsonPath("$.fileType").value("PDF"));
    }

    @Test
    void upload_returns400ForInvalidFile() throws Exception {
        MockMultipartFile file = new MockMultipartFile("file", "resume.exe", "application/exe", "bad".getBytes());

        when(resumeService.upload(any(), eq(CURRENT_USER)))
                .thenThrow(new InvalidFileException("Only these file types are allowed: [pdf, docx]"));

        mockMvc.perform(multipart("/api/resumes/upload").file(file))
                .andExpect(status().isBadRequest());
    }

    @Test
    void list_returnsOnlyCurrentUsersResumes() throws Exception {
        ResumeResponse response = ResumeResponse.builder().id(1L).fileName("resume.pdf").fileType("PDF").build();
        when(resumeService.listForUser(CURRENT_USER)).thenReturn(List.of(response));

        mockMvc.perform(get("/api/resumes"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].fileName").value("resume.pdf"));
    }

    @Test
    void get_returns404WhenResumeNotOwnedByCaller() throws Exception {
        when(resumeService.getForUser(eq(999L), eq(CURRENT_USER))).thenThrow(new ResumeNotFoundException(999L));

        mockMvc.perform(get("/api/resumes/999"))
                .andExpect(status().isNotFound());
    }

    @Test
    void delete_returns204OnSuccess() throws Exception {
        mockMvc.perform(delete("/api/resumes/1").with(authentication(asCurrentUser())))
                .andExpect(status().isNoContent());
    }
}
