package com.careerpulse.careerpulse_backend.service;

import com.careerpulse.careerpulse_backend.entity.ResumeAnalysis;
import com.careerpulse.careerpulse_backend.entity.User;
import com.careerpulse.careerpulse_backend.exception.AnalysisNotFoundException;
import com.careerpulse.careerpulse_backend.exception.ReportGenerationException;
import com.careerpulse.careerpulse_backend.repository.ResumeAnalysisRepository;
import com.careerpulse.careerpulse_backend.util.PdfReportGenerator;
import com.careerpulse.careerpulse_backend.util.ResumeAnalysisMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.awt.*;
import java.io.IOException;
import java.time.format.DateTimeFormatter;

@Service
@RequiredArgsConstructor
public class ReportServiceImpl implements ReportService {

    private static final Color GREEN = new Color(0x16, 0xA3, 0x4A);
    private static final Color AMBER = new Color(0xF5, 0x9E, 0x0B);
    private static final Color RED = new Color(0xDC, 0x26, 0x26);

    private final ResumeAnalysisRepository resumeAnalysisRepository;

    @Override
    public GeneratedReport generateReport(Long analysisId, User owner) {
        ResumeAnalysis analysis = resumeAnalysisRepository.findByIdAndOwner(analysisId, owner.getId())
                .orElseThrow(() -> new AnalysisNotFoundException(analysisId));

        try (PdfReportGenerator pdf = new PdfReportGenerator()) {
            pdf.drawTitle("CareerPulse AI — Resume Analysis Report");
            pdf.drawSubtitle("Generated " + java.time.LocalDateTime.now().format(
                    DateTimeFormatter.ofPattern("MMMM d, yyyy 'at' h:mm a")));

            pdf.drawSectionHeader("Overview");
            pdf.drawKeyValue("Candidate", owner.getName());
            pdf.drawKeyValue("Email", owner.getEmail());
            pdf.drawKeyValue("Resume", analysis.getResume().getFileName());
            pdf.drawKeyValue("Analyzed on", analysis.getAnalyzedAt().format(
                    DateTimeFormatter.ofPattern("MMMM d, yyyy")));
            if (analysis.getJobDescription() != null) {
                pdf.drawKeyValue("Matched against",
                        analysis.getJobDescription().getJobTitle() != null
                                ? analysis.getJobDescription().getJobTitle()
                                : "a job description");
            }

            pdf.drawSectionHeader(analysis.getJobDescription() != null ? "ATS Compatibility" : "ATS Score");
            pdf.drawScoreBar("Score", analysis.getAtsScore(), colorFor(analysis.getAtsScore()));

            if (analysis.getJobDescription() != null) {
                pdf.drawSectionHeader("Job Match");
                if (analysis.getSkillMatchPercent() != null) {
                    pdf.drawScoreBar("Skill match", analysis.getSkillMatchPercent().intValue(),
                            colorFor(analysis.getSkillMatchPercent().intValue()));
                }
                if (analysis.getKeywordMatchPercent() != null) {
                    pdf.drawScoreBar("Keyword match", analysis.getKeywordMatchPercent().intValue(),
                            colorFor(analysis.getKeywordMatchPercent().intValue()));
                }
                if (analysis.getExperienceMatchPercent() != null) {
                    pdf.drawScoreBar("Experience match", analysis.getExperienceMatchPercent().intValue(),
                            colorFor(analysis.getExperienceMatchPercent().intValue()));
                }
                if (analysis.getInterviewProbability() != null) {
                    pdf.drawScoreBar("Interview probability", analysis.getInterviewProbability().intValue(),
                            colorFor(analysis.getInterviewProbability().intValue()));
                }
            }

            pdf.drawSectionHeader("Strengths");
            pdf.drawBulletList(ResumeAnalysisMapper.split(analysis.getStrengths()));

            pdf.drawSectionHeader("Weaknesses");
            pdf.drawBulletList(ResumeAnalysisMapper.split(analysis.getWeaknesses()));

            pdf.drawSectionHeader(analysis.getJobDescription() != null ? "Missing Keywords" : "Missing Skills");
            pdf.drawBulletList(ResumeAnalysisMapper.split(analysis.getMissingSkills()));

            pdf.drawSectionHeader("Grammar Suggestions");
            pdf.drawBulletList(ResumeAnalysisMapper.split(analysis.getGrammarSuggestions()));

            pdf.drawSectionHeader("Formatting Suggestions");
            pdf.drawBulletList(ResumeAnalysisMapper.split(analysis.getFormattingSuggestions()));

            pdf.drawSectionHeader("Project Suggestions");
            pdf.drawBulletList(ResumeAnalysisMapper.split(analysis.getProjectSuggestions()));

            pdf.drawSectionHeader("Career Suggestions");
            pdf.drawBulletList(ResumeAnalysisMapper.split(analysis.getCareerSuggestions()));

            byte[] content = pdf.finish();
            String fileName = "careerpulse-report-" + analysisId + ".pdf";
            return new GeneratedReport(content, fileName);

        } catch (IOException ex) {
            throw new ReportGenerationException("Failed to generate PDF report", ex);
        }
    }

    private Color colorFor(int score) {
        if (score >= 80) return GREEN;
        if (score >= 60) return AMBER;
        return RED;
    }
}
