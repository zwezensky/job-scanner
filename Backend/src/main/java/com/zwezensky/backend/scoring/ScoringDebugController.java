package com.zwezensky.backend.scoring;

import com.zwezensky.backend.job.Job;
import com.zwezensky.backend.job.JobRepository;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

// Temporary: scores one stored job by hand. Removed in 6g, once scoring runs in the pipeline.
@RestController
@RequestMapping("/api/jobs")
public class ScoringDebugController {

    // Stand-in until the profile file arrives in 6c.
    private static final String PLACEHOLDER_PROFILE = """
            Senior software engineer with 10 years of Java and Spring Boot (Spring Data JPA,
            PostgreSQL, MySQL, Liquibase), plus Angular and some React. Looking for senior or
            staff backend or full-stack roles, remote in the US or in Colorado.
            """;

    private final JobRepository jobRepository;
    private final ClaudeScorerService claudeScorerService;

    public ScoringDebugController(JobRepository jobRepository, ClaudeScorerService claudeScorerService) {
        this.jobRepository = jobRepository;
        this.claudeScorerService = claudeScorerService;
    }

    @PostMapping("/{id}/score")
    public FitResult scoreJob(@PathVariable Long id) {
        Job job = jobRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        return claudeScorerService.scoreJob(PLACEHOLDER_PROFILE, job);
    }
}
