package com.careerpulse.careerpulse_backend.util;

import com.careerpulse.careerpulse_backend.entity.AnalysisHistory;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Builds a dynamic {@link Specification} for {@linkAnalysisHistory}
 * queries based on whichever filters the caller actually supplied.
 * Every filter parameter is optional except {@code userId}, which is
 * always applied — a user can only ever see their own history.
 */
public final class AnalysisHistorySpecifications {

    private AnalysisHistorySpecifications() {
    }

    public static Specification<AnalysisHistory> build(
            Long userId,
            String search,
            Integer minScore,
            Integer maxScore,
            LocalDateTime from,
            LocalDateTime to) {

        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();

            predicates.add(cb.equal(root.get("user").get("id"), userId));

            if (search != null && !search.isBlank()) {
                predicates.add(cb.like(cb.lower(root.get("resumeName")), "%" + search.toLowerCase() + "%"));
            }
            if (minScore != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.get("atsScore"), minScore));
            }
            if (maxScore != null) {
                predicates.add(cb.lessThanOrEqualTo(root.get("atsScore"), maxScore));
            }
            if (from != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.get("createdAt"), from));
            }
            if (to != null) {
                predicates.add(cb.lessThanOrEqualTo(root.get("createdAt"), to));
            }

            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }
}
