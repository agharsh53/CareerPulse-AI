package com.careerpulse.careerpulse_backend.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

/**
 * Maps to the `analysis_history` table defined in Phase 2.
 *
 * Deliberately denormalized (`resumeName`, `atsScore` copied from the
 * `Resume`/`ResumeAnalysis` at write time) so the history/dashboard
 * screens built in Phase 9/10 can list entries without joining across
 * three tables on every request. One row per `ResumeAnalysis`, created
 * automatically whenever an analysis is saved — see
 * {#@link com.careerpulse.service.AnalysisHistoryService}.
 */
@Entity
@Table(name = "analysis_history")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AnalysisHistory {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "analysis_id", nullable = false, unique = true)
    private ResumeAnalysis analysis;

    @Column(name = "resume_name", nullable = false, length = 255)
    private String resumeName;

    @Column(name = "ats_score", nullable = false)
    private Integer atsScore;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
    }
}
