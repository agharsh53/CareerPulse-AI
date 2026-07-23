package com.careerpulse.careerpulse_backend.entity;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Maps to the `resume_analyses` table defined in Phase 2.
 * `jobDescription` and the match-percentage fields stay null until
 * Phase 8 (job description matching) populates them.
 */
@Entity
@Table(name = "resume_analyses")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ResumeAnalysis {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "resume_id", nullable = false)
    private Resume resume;

    // Upgraded from a plain FK column to a proper relationship now that
    // JobDescription exists (was scaffolded as a bare Long in Phase 7,
    // as planned). Null for analyses run without a job description.
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "job_description_id")
    private JobDescription jobDescription;

    @Column(name = "ats_score", nullable = false)
    private Integer atsScore;

    @Lob
    @Column(columnDefinition = "TEXT")
    private String strengths;

    @Lob
    @Column(columnDefinition = "TEXT")
    private String weaknesses;

    @Lob
    @Column(name = "missing_skills", columnDefinition = "TEXT")
    private String missingSkills;

    @Lob
    @Column(name = "grammar_suggestions", columnDefinition = "TEXT")
    private String grammarSuggestions;

    @Lob
    @Column(name = "formatting_suggestions", columnDefinition = "TEXT")
    private String formattingSuggestions;

    @Lob
    @Column(name = "project_suggestions", columnDefinition = "TEXT")
    private String projectSuggestions;

    @Lob
    @Column(name = "career_suggestions", columnDefinition = "TEXT")
    private String careerSuggestions;

    @Column(name = "skill_match_percent", precision = 5, scale = 2)
    private BigDecimal skillMatchPercent;

    @Column(name = "keyword_match_percent", precision = 5, scale = 2)
    private BigDecimal keywordMatchPercent;

    @Column(name = "experience_match_percent", precision = 5, scale = 2)
    private BigDecimal experienceMatchPercent;

    @Column(name = "interview_probability", precision = 5, scale = 2)
    private BigDecimal interviewProbability;

    @Column(name = "analyzed_at", nullable = false, updatable = false)
    private LocalDateTime analyzedAt;

    @PrePersist
    protected void onCreate() {
        analyzedAt = LocalDateTime.now();
    }
}
