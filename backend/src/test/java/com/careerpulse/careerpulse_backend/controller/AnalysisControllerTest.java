package com.careerpulse.careerpulse_backend.controller;

import com.careerpulse.careerpulse_backend.dto.request.JobDescriptionRequest;
import com.careerpulse.careerpulse_backend.dto.response.ResumeAnalysisResponse;
import com.careerpulse.careerpulse_backend.entity.Role;
import com.careerpulse.careerpulse_backend.entity.User;
import com.careerpulse.careerpulse_backend.exception.AnalysisNotFoundException;
import com.careerpulse.careerpulse_backend.exception.GeminiApiException;
import com.careerpulse.careerpulse_backend.security.JwtFilter;
import com.careerpulse.careerpulse_backend.security.JwtUtil;
import com.careerpulse.careerpulse_backend.service.JobMatchService;
import com.careerpulse.careerpulse_backend.service.ResumeAnalysisService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(AnalysisController.class)
@AutoConfigureMockMvc(addFilters = false)
class AnalysisControllerTest {

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private ResumeAnalysisService resumeAnalysisService;
    @MockBean
    private JobMatchService jobMatchService;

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
    void analyze_returns201WithAnalysisResult() throws Exception {
        ResumeAnalysisResponse response = ResumeAnalysisResponse.builder()
                .analysisId(99L).resumeId(10L).atsScore(85)
                .strengths(List.of("Strong Java background")).build();

        when(resumeAnalysisService.analyze(eq(10L), eq(CURRENT_USER))).thenReturn(response);

        mockMvc.perform(post("/api/analysis/10"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.atsScore").value(85))
                .andExpect(jsonPath("$.analysisId").value(99));
    }

    @Test
    void analyze_returns502WhenGeminiCallFails() throws Exception {
        when(resumeAnalysisService.analyze(eq(10L), eq(CURRENT_USER)))
                .thenThrow(new GeminiApiException("Gemini API rejected the request"));

        mockMvc.perform(post("/api/analysis/10"))
                .andExpect(status().isBadGateway());
    }

    @Test
    void match_returns201WithMatchPercentages() throws Exception {
        JobDescriptionRequest request = new JobDescriptionRequest();
        request.setJobTitle("Backend Engineer");
        request.setDescriptionText("We need someone with 3+ years of Java and Spring Boot experience building APIs.");

        ResumeAnalysisResponse response = ResumeAnalysisResponse.builder()
                .analysisId(100L).resumeId(10L).atsScore(72)
                .skillMatchPercent(java.math.BigDecimal.valueOf(80)).build();

        when(jobMatchService.match(eq(10L), any(), eq(CURRENT_USER))).thenReturn(response);

        mockMvc.perform(post("/api/analysis/10/match")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.skillMatchPercent").value(80));
    }

    @Test
    void match_returns400WhenJobDescriptionTooShort() throws Exception {
        JobDescriptionRequest request = new JobDescriptionRequest();
        request.setDescriptionText("too short");

        mockMvc.perform(post("/api/analysis/10/match")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void getById_returns404WhenAnalysisNotOwnedByCaller() throws Exception {
        when(resumeAnalysisService.getById(eq(999L), eq(CURRENT_USER)))
                .thenThrow(new AnalysisNotFoundException(999L));

        mockMvc.perform(get("/api/analysis/999"))
                .andExpect(status().isNotFound());
    }
}
