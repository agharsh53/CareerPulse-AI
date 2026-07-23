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
import com.careerpulse.careerpulse_backend.util.GeminiPromptBuilder;
import com.careerpulse.careerpulse_backend.util.GeminiResponseParser;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class ResumeAnalysisServiceImpl implements ResumeAnalysisService {

    private static final String LIST_DELIMITER = "\n";

    private final ResumeRepository resumeRepository;
    private final ResumeAnalysisRepository resumeAnalysisRepository;
    private final ResumeParsingService resumeParsingService;
    private final GeminiClient geminiClient;
    private final GeminiResponseParser responseParser;
    private final AnalysisHistoryService analysisHistoryService;


    @Override
    @Transactional
    public ResumeAnalysisResponse analyze(Long resumeId, User owner) {
        // Ensures parsedText is populated; a no-op if it already is
        // (see ResumeParsingServiceImpl — it skips re-extraction).
        resumeParsingService.parse(resumeId, owner);

        Resume resume = resumeRepository.findByIdAndUserId(resumeId, owner.getId())
                .orElseThrow(() -> new ResumeNotFoundException(resumeId));

        String prompt = GeminiPromptBuilder.buildResumeAnalysisPrompt(resume.getParsedText());
        String rawResponse = geminiClient.generateContent(prompt);
        GeminiAnalysisResult result = responseParser.parse(rawResponse);

        ResumeAnalysis analysis = ResumeAnalysis.builder()
                .resume(resume)
                .atsScore(result.atsScore())
                .strengths(join(result.strengths()))
                .weaknesses(join(result.weaknesses()))
                .missingSkills(join(result.missingSkills()))
                .grammarSuggestions(join(result.grammarSuggestions()))
                .formattingSuggestions(join(result.formattingSuggestions()))
                .projectSuggestions(join(result.projectSuggestions()))
                .careerSuggestions(join(result.careerSuggestions()))
                .build();

        analysis = resumeAnalysisRepository.save(analysis);
        analysisHistoryService.record(analysis,owner);
        log.info("Analysis {} created for resume {} (ATS score {})", analysis.getId(), resumeId, analysis.getAtsScore());

        return toResponse(analysis);
    }

    @Override
    public ResumeAnalysisResponse getById(Long analysisId, User owner) {
        ResumeAnalysis analysis = resumeAnalysisRepository.findByIdAndOwner(analysisId, owner.getId())
                .orElseThrow(() -> new AnalysisNotFoundException(analysisId));
        return toResponse(analysis);
    }

    @Override
    public List<ResumeAnalysisResponse> listForResume(Long resumeId, User owner) {
        // Ownership check on the resume itself before listing its analyses.
        resumeRepository.findByIdAndUserId(resumeId, owner.getId())
                .orElseThrow(() -> new ResumeNotFoundException(resumeId));

        return resumeAnalysisRepository.findByResumeIdOrderByAnalyzedAtDesc(resumeId)
                .stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
    }

    private String join(List<String> items) {
        return items == null || items.isEmpty() ? "" : String.join(LIST_DELIMITER, items);
    }

    private List<String> split(String text) {
        if (text == null || text.isBlank()) {
            return List.of();
        }
        return Arrays.stream(text.split(LIST_DELIMITER))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .collect(Collectors.toList());
    }

    private ResumeAnalysisResponse toResponse(ResumeAnalysis analysis) {
        return ResumeAnalysisResponse.builder()
                .analysisId(analysis.getId())
                .resumeId(analysis.getResume().getId())
                .atsScore(analysis.getAtsScore())
                .strengths(split(analysis.getStrengths()))
                .weaknesses(split(analysis.getWeaknesses()))
                .missingSkills(split(analysis.getMissingSkills()))
                .grammarSuggestions(split(analysis.getGrammarSuggestions()))
                .formattingSuggestions(split(analysis.getFormattingSuggestions()))
                .projectSuggestions(split(analysis.getProjectSuggestions()))
                .careerSuggestions(split(analysis.getCareerSuggestions()))
                .analyzedAt(analysis.getAnalyzedAt())
                .build();
    }
}
