package com.example.ats.service;

import com.example.ats.dto.JobTypesResponse;
import jakarta.annotation.PostConstruct;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ClassPathResource;
import org.springframework.core.io.Resource;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.*;

@Service
public class JobDescriptionService {

    @Value("${jd.folder}")
    private String jdFolder;

    // Maps file key (e.g. "software_engineer") -> human-readable label + description
    private static final Map<String, String[]> JD_METADATA = new LinkedHashMap<>();

    static {
        JD_METADATA.put("software_engineer",    new String[]{"Software Engineer",         "General SWE roles at product companies"});
        JD_METADATA.put("backend_developer",    new String[]{"Backend Developer",          "Java / Node / Python backend positions"});
        JD_METADATA.put("frontend_developer",   new String[]{"Frontend Developer",         "React / Angular / Vue frontend roles"});
        JD_METADATA.put("fullstack_developer",  new String[]{"Full-Stack Developer",       "End-to-end web development roles"});
        JD_METADATA.put("ai_ml_engineer",       new String[]{"AI / ML Engineer",           "Machine learning and AI research/product roles"});
        JD_METADATA.put("data_scientist",       new String[]{"Data Scientist",             "Data analysis, modelling, and insights"});
        JD_METADATA.put("devops_engineer",      new String[]{"DevOps / Cloud Engineer",    "CI/CD, infrastructure, and cloud platforms"});
    }

    /**
     * Returns the JD text for a given job type key.
     * Falls back to a minimal placeholder if the file is missing.
     */
    public String getJdForJobType(String jobTypeKey) {
        if (jobTypeKey == null || jobTypeKey.isBlank()) {
            throw new IllegalArgumentException("Job type key cannot be blank.");
        }

        String key = jobTypeKey.trim().toLowerCase().replace(" ", "_").replace("-", "_");

        if (!JD_METADATA.containsKey(key)) {
            throw new IllegalArgumentException(
                "Unknown job type: '" + jobTypeKey + "'. " +
                "Available types: " + String.join(", ", JD_METADATA.keySet())
            );
        }

        try {
            Resource resource = new ClassPathResource(jdFolder + "/" + key + ".txt");
            return new String(resource.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            // Should not happen — files are bundled in resources
            throw new RuntimeException("JD file not found for job type: " + key, e);
        }
    }

    /**
     * Returns a list of all available predefined job types for the frontend dropdown.
     */
    public JobTypesResponse getAvailableJobTypes() {
        List<JobTypesResponse.JobType> types = new ArrayList<>();
        for (Map.Entry<String, String[]> entry : JD_METADATA.entrySet()) {
            types.add(new JobTypesResponse.JobType(
                entry.getKey(),
                entry.getValue()[0],
                entry.getValue()[1]
            ));
        }
        return new JobTypesResponse(types);
    }

    public boolean isValidJobType(String key) {
        if (key == null) return false;
        return JD_METADATA.containsKey(key.trim().toLowerCase().replace(" ", "_").replace("-", "_"));
    }

    public String getLabelForJobType(String key) {
        String[] meta = JD_METADATA.get(key.trim().toLowerCase().replace(" ", "_").replace("-", "_"));
        return meta != null ? meta[0] : key;
    }
}
