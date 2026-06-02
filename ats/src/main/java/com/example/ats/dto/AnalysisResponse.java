package com.example.ats.dto;


import java.util.List;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
public class AnalysisResponse {

    private int atsScore;
    private ScoreBreakdown scoreBreakdown;
    private List<String> matchedKeywords;
    private List<String> missingKeywords;
    private List<String> strengths;
    private List<String> weaknesses;
    private List<String> improvements;
    private List<String> interviewQuestions;
    private String summary;
    private String analysisMode;  // "GENERAL" | "JOB_TYPE" | "CUSTOM_JD"
    private String jobContext;    // job type name or "Custom JD"

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ScoreBreakdown {
        private int keywords;
        private int formatting;
        private int experience;
        private int skills;
        private int impact;
    }
}

