package com.example.ats.dto;

import java.util.List;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class JobTypesResponse {
    private List<JobType> jobTypes;

    @Data
    @AllArgsConstructor
    @NoArgsConstructor
    public static class JobType {
        private String key;        // e.g. "software_engineer"
        private String label;      // e.g. "Software Engineer"
        private String description;
    }
}
