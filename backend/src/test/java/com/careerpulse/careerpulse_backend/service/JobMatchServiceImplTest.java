package com.careerpulse.careerpulse_backend.service;

import com.careerpulse.careerpulse_backend.client.GeminiClient;
import com.careerpulse.careerpulse_backend.client.JobMatchAnalysisResult;
import com.careerpulse.careerpulse_backend.dto.request.JobDescriptionRequest;
import com.careerpulse.careerpulse_backend.dto.response.ResumeAnalysisResponse;
import com.careerpulse.careerpulse_backend.entity.JobDescription;
import com.careerpulse.careerpulse_backend.entity.Resume;
import com.careerpulse.careerpulse_backend.entity.ResumeAnalysis;
import com.careerpulse.careerpulse_backend.entity.User;
import com.careerpulse.careerpulse_backend.exception.ResumeNotFoundException;
import com.careerpulse.careerpulse_backend.repository.JobDescriptionRepository;
import com.careerpulse.careerpulse_backend.repository.ResumeAnalysisRepository;
import com.careerpulse.careerpulse_backend.repository.ResumeRepository;
import com.careerpulse.careerpulse_backend.util.GeminiResponseParser;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class JobMatchServiceImplTest {

    @Mock
    private ResumeRepository resumeRepository;
    @Mock
    private JobDescriptionRepository jobDescriptionRepository;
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
    private JobMatchServiceImpl jobMatchService;

    private User owner;
    private Resume resume;

    @BeforeEach
    void setUp() {
        owner = User.builder().id(1L).name("Ada Lovelace").email("ada@example.com").build();
        resume = Resume.builder().id(10L).user(owner).fileName("resume.pdf").parsedText("Java developer...").build();
    }

    @Test
    void match_savesJobDescriptionAndReturnsMatchPercentages() {
        JobDescriptionRequest request = new JobDescriptionRequest();
        request.setJobTitle("Backend Engineer");
        request.setDescriptionText("We need someone with Java and Spring Boot experience...");

        JobMatchAnalysisResult geminiResult = new JobMatchAnalysisResult(
                72,
                List.of("Solid Java fundamentals"),
                List.of("No mention of Spring Boot specifically"),
                List.of("Spring Boot", "Kubernetes"),
                List.of(),
                List.of(),
                List.of(),
                List.of(),
                80.0, 65.0, 70.0, 55.0);

        when(resumeRepository.findByIdAndUserId(10L, owner.getId())).thenReturn(Optional.of(resume));
        when(jobDescriptionRepository.save(any(JobDescription.class))).thenAnswer(inv -> {
            JobDescription jd = inv.getArgument(0);
            jd.setId(200L);
            return jd;
        });
        when(geminiClient.generateContent(anyString())).thenReturn("raw-json");
        when(responseParser.parseJobMatch("raw-json")).thenReturn(geminiResult);
        when(resumeAnalysisRepository.save(any(ResumeAnalysis.class))).thenAnswer(inv -> {
            ResumeAnalysis a = inv.getArgument(0);
            a.setId(99L);
            return a;
        });

        ResumeAnalysisResponse response = jobMatchService.match(10L, request, owner);

        assertThat(response.getAtsScore()).isEqualTo(72);
        assertThat(response.getSkillMatchPercent()).isEqualByComparingTo("80.00");
        assertThat(response.getKeywordMatchPercent()).isEqualByComparingTo("65.00");
        assertThat(response.getMissingSkills()).containsExactly("Spring Boot", "Kubernetes");
        assertThat(response.getJobTitle()).isEqualTo("Backend Engineer");

        verify(analysisHistoryService).record(any(ResumeAnalysis.class), eq(owner));
    }

    @Test
    void match_throwsWhenResumeNotOwnedByCaller() {
        JobDescriptionRequest request = new JobDescriptionRequest();
        request.setDescriptionText("Some job description text that is long enough.");

        when(resumeRepository.findByIdAndUserId(10L, owner.getId())).thenReturn(Optional.empty());

        assertThatThrownBy(() -> jobMatchService.match(10L, request, owner))
                .isInstanceOf(ResumeNotFoundException.class);

        verifyNoInteractions(geminiClient, jobDescriptionRepository);
    }
}
