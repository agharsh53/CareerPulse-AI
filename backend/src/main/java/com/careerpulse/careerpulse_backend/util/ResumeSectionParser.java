package com.careerpulse.careerpulse_backend.util;

import com.careerpulse.careerpulse_backend.dto.response.ParsedResumeResponse;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Best-effort structured extraction from raw resume text.
 *
 * This is intentionally heuristic (regex + keyword section headers), not
 * NLP/ML-based — it is meant to give a reasonable structured starting
 * point, with the AI layer in Phase 7 doing the deeper analysis on top
 * of this same raw text.
 */
public final class ResumeSectionParser {

    private static final Pattern EMAIL_PATTERN =
            Pattern.compile("[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}");

    private static final Pattern PHONE_PATTERN =
            Pattern.compile("(\\+?\\d{1,3}[\\s-]?)?(\\(?\\d{3,4}\\)?[\\s-]?)\\d{3}[\\s-]?\\d{3,4}");

    // Section header -> the canonical key we store it under.
    // Order matters: it defines section boundaries as we scan the document.
    private static final Map<Pattern, String> SECTION_HEADERS = new LinkedHashMap<>();

    static {
        SECTION_HEADERS.put(headerPattern("EDUCATION", "ACADEMIC BACKGROUND"), "education");
        SECTION_HEADERS.put(headerPattern("SKILLS", "TECHNICAL SKILLS", "KEY SKILLS"), "skills");
        SECTION_HEADERS.put(headerPattern("PROJECTS", "PERSONAL PROJECTS", "ACADEMIC PROJECTS"), "projects");
        SECTION_HEADERS.put(headerPattern("EXPERIENCE", "WORK EXPERIENCE", "PROFESSIONAL EXPERIENCE",
                "EMPLOYMENT HISTORY"), "experience");
        SECTION_HEADERS.put(headerPattern("CERTIFICATIONS", "CERTIFICATES", "LICENSES"), "certifications");
    }

    private ResumeSectionParser() {
    }

    public static ParsedResumeResponse parse(String rawText) {
        String text = rawText == null ? "" : rawText;
        String[] lines = text.split("\\r?\\n");

        Map<String, StringBuilder> sections = new LinkedHashMap<>();
        String currentSection = null;

        for (String line : lines) {
            String matchedSection = matchSectionHeader(line);
            if (matchedSection != null) {
                currentSection = matchedSection;
                sections.putIfAbsent(currentSection, new StringBuilder());
                continue;
            }
            if (currentSection != null && !line.isBlank()) {
                sections.get(currentSection).append(line.trim()).append("\n");
            }
        }

        return ParsedResumeResponse.builder()
                .name(extractName(lines))
                .email(extractFirst(EMAIL_PATTERN, text))
                .phone(extractFirst(PHONE_PATTERN, text))
                .education(sectionText(sections, "education"))
                .skills(splitToList(sectionText(sections, "skills")))
                .projects(sectionText(sections, "projects"))
                .experience(sectionText(sections, "experience"))
                .certifications(sectionText(sections, "certifications"))
                .rawTextLength(text.length())
                .build();
    }

    private static String extractName(String[] lines) {
        // Heuristic: the first non-blank line that isn't an email/phone
        // and looks like a short "Title Case" line is usually the
        // candidate's name at the top of the document.
        for (String line : lines) {
            String trimmed = line.trim();
            if (trimmed.isEmpty()) continue;
            if (EMAIL_PATTERN.matcher(trimmed).find()) continue;
            if (PHONE_PATTERN.matcher(trimmed).find()) continue;
            if (trimmed.length() > 60) continue;
            return trimmed;
        }
        return null;
    }

    private static String extractFirst(Pattern pattern, String text) {
        Matcher matcher = pattern.matcher(text);
        return matcher.find() ? matcher.group().trim() : null;
    }

    private static String matchSectionHeader(String line) {
        String candidate = line.trim();
        if (candidate.isEmpty() || candidate.length() > 40) return null;

        for (Map.Entry<Pattern, String> entry : SECTION_HEADERS.entrySet()) {
            if (entry.getKey().matcher(candidate).matches()) {
                return entry.getValue();
            }
        }
        return null;
    }

    private static String sectionText(Map<String, StringBuilder> sections, String key) {
        StringBuilder sb = sections.get(key);
        return sb == null ? null : sb.toString().trim();
    }

    private static List<String> splitToList(String sectionText) {
        if (sectionText == null || sectionText.isBlank()) {
            return List.of();
        }
        return List.of(sectionText.split("[,\\n•\\u2022]"))
                .stream()
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .toList();
    }

    private static Pattern headerPattern(String... headers) {
        String alternation = String.join("|", headers);
        // Matches the header optionally followed by a colon, case-insensitive,
        // allowing surrounding whitespace only (a standalone header line).
        return Pattern.compile("(?i)^\\s*(" + alternation + ")\\s*:?\\s*$");
    }
}
