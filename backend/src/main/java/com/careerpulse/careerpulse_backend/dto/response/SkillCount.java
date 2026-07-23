package com.careerpulse.careerpulse_backend.dto.response;

/**
 * One entry in the dashboard's skill distribution chart — a skill and
 * how many of the user's resumes mention it.
 */
public record SkillCount(String skill, long count) {
}
