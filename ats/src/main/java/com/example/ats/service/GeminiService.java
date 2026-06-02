package com.example.ats.service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.WebClientResponseException;

import com.example.ats.dto.AnalysisResponse;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

@Service
public class GeminiService {

    @Value("${gemini.api.key}")
    private String apiKey;

    @Value("${gemini.api.url}")
    private String apiUrl;

    private final WebClient webClient;
    private final ObjectMapper objectMapper;

    public GeminiService(WebClient.Builder webClientBuilder, ObjectMapper objectMapper) {
        this.webClient = webClientBuilder.build();
        this.objectMapper = objectMapper;
    }

    // ─────────────────────────────────────────────
    // MODE 1: General resume analysis (no JD)
    // ─────────────────────────────────────────────
    public AnalysisResponse analyzeGeneral(String resumeText) {
        String prompt = buildGeneralPrompt(resumeText);
        String rawJson = callGemini(prompt);
        AnalysisResponse response = parseGeminiResponse(rawJson);
        response.setAnalysisMode("GENERAL");
        response.setJobContext("General Analysis");
        return response;
    }

    // ─────────────────────────────────────────────
    // MODE 2: Analysis against predefined job type
    // ─────────────────────────────────────────────
    public AnalysisResponse analyzeWithJobType(String resumeText, String jdText, String jobLabel) {
        String prompt = buildJdPrompt(resumeText, jdText, jobLabel);
        String rawJson = callGemini(prompt);
        AnalysisResponse response = parseGeminiResponse(rawJson);
        response.setAnalysisMode("JOB_TYPE");
        response.setJobContext(jobLabel);
        return response;
    }

    // ─────────────────────────────────────────────
    // MODE 3: Analysis against custom pasted JD
    // ─────────────────────────────────────────────
    public AnalysisResponse analyzeWithCustomJd(String resumeText, String customJd) {
        String prompt = buildJdPrompt(resumeText, customJd, "Custom Job Description");
        String rawJson = callGemini(prompt);
        AnalysisResponse response = parseGeminiResponse(rawJson);
        response.setAnalysisMode("CUSTOM_JD");
        response.setJobContext("Custom JD");
        return response;
    }

    // ─────────────────────────────────────────────
    // PROMPT BUILDERS
    // ─────────────────────────────────────────────

    private String buildGeneralPrompt(String resumeText) {
        return """
            You are an expert ATS (Applicant Tracking System) analyst and career coach with 15+ years of experience.
            Analyze the following resume and provide a comprehensive evaluation.

            RESUME TEXT:
            ---
            %s
            ---

            Respond ONLY with a valid JSON object (no markdown, no code blocks, no extra text) in this exact structure:
            {
              "atsScore": <integer 0-100>,
              "scoreBreakdown": {
                "keywords": <integer 0-100>,
                "formatting": <integer 0-100>,
                "experience": <integer 0-100>,
                "skills": <integer 0-100>,
                "impact": <integer 0-100>
              },
              "matchedKeywords": [<list of strong keywords/skills found in resume>],
              "missingKeywords": [<list of important keywords typically expected for this profile but missing>],
              "strengths": [<3-5 specific strengths observed in this resume>],
              "weaknesses": [<3-5 specific weaknesses or gaps>],
              "improvements": [<5-7 concrete, actionable improvement suggestions>],
              "interviewQuestions": [<8-10 likely interview questions based on this resume's content>],
              "summary": "<2-3 sentence overall assessment>"
            }
            """.formatted(resumeText);
    }

    private String buildJdPrompt(String resumeText, String jdText, String jobLabel) {
        return """
            You are an expert ATS (Applicant Tracking System) analyst and career coach with 15+ years of experience.
            Analyze the following resume specifically against the provided Job Description for the role of "%s".

            RESUME TEXT:
            ---
            %s
            ---

            JOB DESCRIPTION:
            ---
            %s
            ---

            Evaluate how well this resume matches the job description and provide a comprehensive ATS analysis.
            Focus on keyword matching, required vs present skills, experience alignment, and actionable gaps.

            Respond ONLY with a valid JSON object (no markdown, no code blocks, no extra text) in this exact structure:
            {
              "atsScore": <integer 0-100 representing match with THIS specific JD>,
              "scoreBreakdown": {
                "keywords": <integer 0-100, keyword match with JD>,
                "formatting": <integer 0-100, resume formatting quality>,
                "experience": <integer 0-100, experience relevance to JD>,
                "skills": <integer 0-100, skills match with JD requirements>,
                "impact": <integer 0-100, quantified achievements and impact>
              },
              "matchedKeywords": [<keywords/skills present in BOTH resume and JD>],
              "missingKeywords": [<important keywords from JD that are MISSING from resume>],
              "strengths": [<3-5 specific strengths relative to THIS job>],
              "weaknesses": [<3-5 specific gaps relative to THIS job's requirements>],
              "improvements": [<5-7 concrete improvements to better match THIS specific JD>],
              "interviewQuestions": [<8-10 likely interview questions for THIS role based on the JD and resume>],
              "summary": "<2-3 sentence overall assessment of fit for this specific role>"
            }
            """.formatted(jobLabel, resumeText, jdText);
    }

    // ─────────────────────────────────────────────
    // GEMINI API CALL
    // ─────────────────────────────────────────────

    private String callGemini(String prompt) {
        Map<String, Object> requestBody = Map.of(
            "contents", List.of(
                Map.of("parts", List.of(
                    Map.of("text", prompt)
                ))
            ),
            "generationConfig", Map.of(
                "temperature", 0.3,
                "topK", 40,
                "topP", 0.95,
                "maxOutputTokens", 2048
            )
        );

        try {
            String responseBody = webClient
                .post()
                .uri(apiUrl + "?key=" + apiKey)
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(requestBody)
                .retrieve()
                .bodyToMono(String.class)
                .block();

            return extractTextFromGeminiResponse(responseBody);

        } catch (WebClientResponseException e) {
            String body = e.getResponseBodyAsString();
            if (e.getStatusCode().value() == 400) {
                throw new RuntimeException("Gemini API error (400): Check your API key or request format. Details: " + body);
            } else if (e.getStatusCode().value() == 429) {
                throw new RuntimeException("Gemini API rate limit exceeded. Please wait a moment and try again.");
            } else if (e.getStatusCode().value() == 403) {
                throw new RuntimeException("Gemini API key is invalid or not authorized. Get a free key at https://aistudio.google.com/app/apikey");
            }
            throw new RuntimeException("Gemini API error (" + e.getStatusCode().value() + "): " + body);
        } catch (Exception e) {
            throw new RuntimeException("Failed to connect to Gemini API: " + e.getMessage(), e);
        }
    }

    private String extractTextFromGeminiResponse(String responseBody) throws Exception {
        JsonNode root = objectMapper.readTree(responseBody);
        JsonNode candidates = root.path("candidates");
        if (candidates.isEmpty()) {
            JsonNode error = root.path("error");
            if (!error.isMissingNode()) {
                throw new RuntimeException("Gemini error: " + error.path("message").asText());
            }
            throw new RuntimeException("Gemini returned no candidates. Response: " + responseBody);
        }
        return candidates.get(0)
                         .path("content")
                         .path("parts")
                         .get(0)
                         .path("text")
                         .asText();
    }

    // ─────────────────────────────────────────────
    // RESPONSE PARSER
    // ─────────────────────────────────────────────

    private AnalysisResponse parseGeminiResponse(String rawText) {
        try {
            // Strip markdown code fences if Gemini wraps response in ```json ... ```
            String cleaned = rawText.trim();
            if (cleaned.startsWith("```")) {
                cleaned = cleaned.replaceAll("^```(?:json)?\\s*", "").replaceAll("\\s*```$", "").trim();
            }

            JsonNode root = objectMapper.readTree(cleaned);

            AnalysisResponse.ScoreBreakdown breakdown = AnalysisResponse.ScoreBreakdown.builder()
                .keywords(root.path("scoreBreakdown").path("keywords").asInt(0))
                .formatting(root.path("scoreBreakdown").path("formatting").asInt(0))
                .experience(root.path("scoreBreakdown").path("experience").asInt(0))
                .skills(root.path("scoreBreakdown").path("skills").asInt(0))
                .impact(root.path("scoreBreakdown").path("impact").asInt(0))
                .build();

            return AnalysisResponse.builder()
                .atsScore(root.path("atsScore").asInt(0))
                .scoreBreakdown(breakdown)
                .matchedKeywords(parseStringList(root, "matchedKeywords"))
                .missingKeywords(parseStringList(root, "missingKeywords"))
                .strengths(parseStringList(root, "strengths"))
                .weaknesses(parseStringList(root, "weaknesses"))
                .improvements(parseStringList(root, "improvements"))
                .interviewQuestions(parseStringList(root, "interviewQuestions"))
                .summary(root.path("summary").asText("No summary available."))
                .build();

        } catch (Exception e) {
            throw new RuntimeException(
                "Failed to parse Gemini response as JSON. Raw response: " + rawText.substring(0, Math.min(300, rawText.length())),
                e
            );
        }
    }

    private List<String> parseStringList(JsonNode root, String fieldName) {
        List<String> result = new ArrayList<>();
        JsonNode array = root.path(fieldName);
        if (array.isArray()) {
            for (JsonNode item : array) {
                result.add(item.asText());
            }
        }
        return result;
    }
}
