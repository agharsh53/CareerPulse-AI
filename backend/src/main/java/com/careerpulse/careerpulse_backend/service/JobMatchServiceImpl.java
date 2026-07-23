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
import com.careerpulse.careerpulse_backend.util.GeminiPromptBuilder;
import com.careerpulse.careerpulse_backend.util.GeminiResponseParser;
import com.careerpulse.careerpulse_backend.util.ResumeAnalysisMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

@Service
@RequiredArgsConstructor
@Slf4j
public class JobMatchServiceImpl implements JobMatchService {

    private final ResumeRepository resumeRepository;
    private final JobDescriptionRepository jobDescriptionRepository;
    private final ResumeAnalysisRepository resumeAnalysisRepository;
    private final ResumeParsingService resumeParsingService;
    private final GeminiClient geminiClient;
    private final GeminiResponseParser responseParser;
    private final AnalysisHistoryService analysisHistoryService;

    @Override
    @Transactional
    public ResumeAnalysisResponse match(Long resumeId, JobDescriptionRequest request, User owner) {
        // Ensures parsedText is populated; a no-op if it already is.
        resumeParsingService.parse(resumeId, owner);

        Resume resume = resumeRepository.findByIdAndUserId(resumeId, owner.getId())
                .orElseThrow(() -> new ResumeNotFoundException(resumeId));

        JobDescription jobDescription = JobDescription.builder()
                .user(owner)
                .jobTitle(request.getJobTitle())
                .descriptionText(request.getDescriptionText())
                .build();
        jobDescription = jobDescriptionRepository.save(jobDescription);

        String prompt = GeminiPromptBuilder.buildJobMatchPrompt(resume.getParsedText(), request.getDescriptionText());
        String rawResponse = geminiClient.generateContent(prompt);
        JobMatchAnalysisResult result = responseParser.parseJobMatch(rawResponse);

        ResumeAnalysis analysis = ResumeAnalysis.builder()
                .resume(resume)
                .jobDescription(jobDescription)
                .atsScore(result.atsCompatibility())
                .strengths(ResumeAnalysisMapper.join(result.strengths()))
                .weaknesses(ResumeAnalysisMapper.join(result.weaknesses()))
                // The job-description-matching phase asks Gemini for
                // "missing keywords" specifically (vs. the general
                // "missing skills" of a plain analysis) — both map onto
                // the same missing_skills column, since the schema
                // doesn't distinguish them and the concepts largely
                // overlap once a job description is in play.
                .missingSkills(ResumeAnalysisMapper.join(result.missingKeywords()))
                .grammarSuggestions(ResumeAnalysisMapper.join(result.grammarSuggestions()))
                .formattingSuggestions(ResumeAnalysisMapper.join(result.formattingSuggestions()))
                .projectSuggestions(ResumeAnalysisMapper.join(result.projectSuggestions()))
                .careerSuggestions(ResumeAnalysisMapper.join(result.careerSuggestions()))
                .skillMatchPercent(toBigDecimal(result.skillMatchPercent()))
                .keywordMatchPercent(toBigDecimal(result.keywordMatchPercent()))
                .experienceMatchPercent(toBigDecimal(result.experienceMatchPercent()))
                .interviewProbability(toBigDecimal(result.interviewProbability()))
                .build();

        analysis = resumeAnalysisRepository.save(analysis);
        analysisHistoryService.record(analysis, owner);
        log.info("Job-match analysis {} created for resume {} against job description {} (ATS compatibility {})",
                analysis.getId(), resumeId, jobDescription.getId(), analysis.getAtsScore());

        return ResumeAnalysisMapper.toResponse(analysis);
    }

    private BigDecimal toBigDecimal(Double value) {
        return value == null ? null : BigDecimal.valueOf(value).setScale(2, java.math.RoundingMode.HALF_UP);
    }
}
