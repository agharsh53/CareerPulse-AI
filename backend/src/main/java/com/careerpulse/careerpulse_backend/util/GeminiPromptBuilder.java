package com.careerpulse.careerpulse_backend.util;

/**
 * Builds the prompt sent to Gemini for resume analysis.
 *
 * The prompt asks for a fixed JSON shape (matching {@code GeminiAnalysisResult})
 * and is paired with {@code responseMimeType: application/json} on the
 * request (see GeminiModels), which
 * constrains Gemini to emit valid JSON rather than prose — removing most
 * of the need for fragile text-scraping on the response side.
 */
public final class GeminiPromptBuilder {

    private GeminiPromptBuilder() {
    }

    public static String buildResumeAnalysisPrompt(String resumeText) {
        return """
                You are an expert technical recruiter and ATS (Applicant Tracking System) specialist.
                Analyze the following resume text and evaluate it as an ATS would, then give a recruiter's
                qualitative assessment on top of that.

                Respond with ONLY a JSON object (no markdown, no code fences, no commentary) with exactly
                these fields:

                {
                  "atsScore": <integer 0-100, how well this resume would score in an ATS scan>,
                  "strengths": [<3-6 short strings, specific strengths of this resume>],
                  "weaknesses": [<3-6 short strings, specific weaknesses of this resume>],
                  "missingSkills": [<short strings, in-demand skills for this candidate's apparent field that are absent from the resume>],
                  "grammarSuggestions": [<short strings, concrete grammar/wording fixes; empty array if none found>],
                  "formattingSuggestions": [<short strings, concrete formatting/structure fixes>],
                  "projectSuggestions": [<short strings, ideas for projects that would strengthen this resume>],
                  "careerSuggestions": [<short strings, career-path or positioning advice>]
                }

                Rules:
                - atsScore must be a plain integer, not a string.
                - Every other field must be a JSON array of short strings, even if it only has one item.
                - Use an empty array [] for a field with nothing to report — never null, never omit the field.
                - Base every point strictly on the resume text below. Do not invent employers, dates, or
                  credentials that are not present in the text.
                - Keep each string concise (under ~20 words) — these are bullet points, not paragraphs.

                RESUME TEXT:
                ---
                %s
                ---
                """.formatted(resumeText == null ? "" : resumeText.trim());
    }

    public static String buildJobMatchPrompt(String resumeText, String jobDescriptionText) {
        return """
                You are an expert technical recruiter and ATS (Applicant Tracking System) specialist.
                Compare the following resume against the following job description, the way an ATS and
                a recruiter both would, and evaluate how good a match this candidate is for this specific role.

                Respond with ONLY a JSON object (no markdown, no code fences, no commentary) with exactly
                these fields:

                {
                  "atsCompatibility": <integer 0-100, how well this resume would pass an ATS scan configured for this job description>,
                  "strengths": [<3-6 short strings, ways this resume matches what the job description asks for>],
                  "weaknesses": [<3-6 short strings, ways this resume falls short of what the job description asks for>],
                  "missingKeywords": [<short strings, important keywords/skills/tools from the job description that are absent from the resume>],
                  "grammarSuggestions": [<short strings, concrete grammar/wording fixes; empty array if none found>],
                  "formattingSuggestions": [<short strings, concrete formatting/structure fixes>],
                  "projectSuggestions": [<short strings, project ideas that would specifically close gaps versus this job description>],
                  "careerSuggestions": [<short strings, advice on how to position for this specific role>],
                  "skillMatchPercent": <number 0-100, percentage of the job description's required skills the resume demonstrates>,
                  "keywordMatchPercent": <number 0-100, percentage of important job-description keywords/phrases present in the resume>,
                  "experienceMatchPercent": <number 0-100, how well the candidate's experience level/domain matches what the role asks for>,
                  "interviewProbability": <number 0-100, your estimate of how likely this candidate is to be selected for an interview for this role>
                }

                Rules:
                - All percentage/score fields must be plain numbers, not strings.
                - Every list field must be a JSON array of short strings, even if it only has one item.
                - Use an empty array [] for a field with nothing to report — never null, never omit the field.
                - Base every point strictly on the two texts below. Do not invent employers, dates, or
                  requirements that are not present in either text.
                - Keep each string concise (under ~20 words) — these are bullet points, not paragraphs.

                RESUME TEXT:
                ---
                %s
                ---

                JOB DESCRIPTION:
                ---
                %s
                ---
                """.formatted(
                resumeText == null ? "" : resumeText.trim(),
                jobDescriptionText == null ? "" : jobDescriptionText.trim());
    }
}
