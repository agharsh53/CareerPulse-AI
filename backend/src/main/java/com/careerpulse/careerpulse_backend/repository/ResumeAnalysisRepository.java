package com.careerpulse.careerpulse_backend.repository;

import com.careerpulse.careerpulse_backend.entity.ResumeAnalysis;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface ResumeAnalysisRepository extends JpaRepository<ResumeAnalysis, Long> {

    List<ResumeAnalysis> findByResumeIdOrderByAnalyzedAtDesc(Long resumeId);

    @Query("SELECT ra FROM ResumeAnalysis ra WHERE ra.id = :id AND ra.resume.user.id = :userId")
    Optional<ResumeAnalysis> findByIdAndOwner(Long id, Long userId);

    @Query("SELECT AVG(ra.atsScore) FROM ResumeAnalysis ra WHERE ra.resume.user.id = :userId")
    Double findAverageAtsScoreByUserId(@Param("userId") Long userId);

    @Query("SELECT MAX(ra.atsScore) FROM ResumeAnalysis ra WHERE ra.resume.user.id = :userId")
    Integer findMaxAtsScoreByUserId(@Param("userId") Long userId);

    /**
     * Native query: groups analyses by calendar month for the dashboard's
     * monthly chart. Kept native (vs. JPQL) since portable date-truncation
     * isn't part of JPQL's function set, and this project targets MySQL
     * specifically (per Phase 2).
     */
    @Query(value = "SELECT DATE_FORMAT(ra.analyzed_at, '%Y-%m') AS month, COUNT(*) AS cnt "
            + "FROM resume_analyses ra JOIN resumes r ON ra.resume_id = r.id "
            + "WHERE r.user_id = :userId AND ra.analyzed_at >= :since "
            + "GROUP BY month ORDER BY month",
            nativeQuery = true)
    List<Object[]> countMonthlyAnalyses(@Param("userId") Long userId, @Param("since") LocalDateTime since);
}
