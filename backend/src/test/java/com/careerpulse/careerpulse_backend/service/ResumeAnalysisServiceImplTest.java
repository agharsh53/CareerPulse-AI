package com.careerpulse.careerpulse_backend.service;

import com.careerpulse.careerpulse_backend.client.GeminiAnalysisResult;
import com.careerpulse.careerpulse_backend.client.GeminiClient;
import com.careerpulse.careerpulse_backend.dto.response.ResumeAnalysisResponse;
import com.careerpulse.careerpulse_backend.entity.Resume;
import com.careerpulse.careerpulse_backend.entity.ResumeAnalysis;
import com.careerpulse.careerpulse_backend.entity.User;
import com.careerpulse.careerpulse_backend.exception.AnalysisNotFoundException;
import com.careerpulse.careerpulse_backend.exception.ResumeNotFoundException;
import com.careerpulse.careerpulse_backend.repository.ResumeAnalysisRepository;
import com.careerpulse.careerpulse_backend.repository.ResumeRepository;
import com.careerpulse.careerpulse_backend.util.GeminiResponseParser;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import static org.assertj.core.api.Assertions.assertThat;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ResumeAnalysisServiceImplTest {

    @Mock
    private ResumeRepository resumeRepository;
    @Mock
    private ResumeAnalysisRepository resumeAnalysisRepository;
    @Mock
    private ResumeParsingService resumeParsingService;
    @Mock
    private GeminiClient geminiClient;
    @Mock
    private GeminiResponseParser responseParser;
    @Mock
    private AnalysisHistoryService analysisHistoryService;

    @InjectMocks
    private ResumeAnalysisServiceImpl analysisService;

    private User owner;
    private Resume resume;

    @BeforeEach
    void setUp() {
        owner = User.builder().id(1L).name("Ada Lovelace").email("ada@example.com").build();
        resume = Resume.builder()
                .id(10L)
                .user(owner)
                .fileName("resume.pdf")
                .parsedText("Experienced Java developer...")
                .build();
    }

    @Test
    void analyze_ordersParsingThenGeminiCallThenSavesResult() {
        GeminiAnalysisResult geminiResult = new GeminiAnalysisResult(
                85,
                List.of("Strong Java background"),
                List.of("No cloud experience listed"),
                List.of("Kubernetes"),
                List.of(),
                List.of("Use consistent bullet formatting"),
                List.of("Build a portfolio project"),
                List.of("Consider a backend-focused role"));

        when(resumeRepository.findByIdAndUserId(10L, owner.getId())).thenReturn(Optional.of(resume));
        when(geminiClient.generateContent(anyString())).thenReturn("raw-gemini-json");
        when(responseParser.parse("raw-gemini-json")).thenReturn(geminiResult);
        when(resumeAnalysisRepository.save(any(ResumeAnalysis.class))).thenAnswer(inv -> {
            ResumeAnalysis a = inv.getArgument(0);
            a.setId(99L);
            return a;
        });

        ResumeAnalysisResponse response = analysisService.analyze(10L, owner);

        assertThat(response.getAtsScore()).isEqualTo(85);
        assertThat(response.getStrengths()).containsExactly("Strong Java background");
        assertThat(response.getMissingSkills()).containsExactly("Kubernetes");

        // Parsing must happen before the Gemini call — verifies the
        // orchestration order, not just that both happened.
        var inOrder = inOrder(resumeParsingService, geminiClient, resumeAnalysisRepository, analysisHistoryService);
        inOrder.verify(resumeParsingService).parse(10L, owner);
        inOrder.verify(geminiClient).generateContent(anyString());
        inOrder.verify(resumeAnalysisRepository).save(any(ResumeAnalysis.class));
        inOrder.verify(analysisHistoryService).record(any(ResumeAnalysis.class), eq(owner));
    }

    @Test
    void analyze_throwsWhenResumeNotOwnedByCaller() {
        when(resumeRepository.findByIdAndUserId(10L, owner.getId())).thenReturn(Optional.empty());

        assertThatThrownBy(() -> analysisService.analyze(10L, owner))
                .isInstanceOf(ResumeNotFoundException.class);

        verifyNoInteractions(geminiClient);
    }

    @Test
    void getById_throwsWhenAnalysisNotOwnedByCaller() {
        when(resumeAnalysisRepository.findByIdAndOwner(50L, owner.getId())).thenReturn(Optional.empty());

        assertThatThrownBy(() -> analysisService.getById(50L, owner))
                .isInstanceOf(AnalysisNotFoundException.class);
    }

    @Test
    void listForResume_throwsWhenResumeNotOwnedByCaller() {
        when(resumeRepository.findByIdAndUserId(10L, owner.getId())).thenReturn(Optional.empty());

        assertThatThrownBy(() -> analysisService.listForResume(10L, owner))
                .isInstanceOf(ResumeNotFoundException.class);

        verifyNoInteractions(resumeAnalysisRepository);
    }
}
