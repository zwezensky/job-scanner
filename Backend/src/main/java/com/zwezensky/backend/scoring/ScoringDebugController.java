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

    private final JobRepository jobRepository;
    private final ClaudeScorerService claudeScorerService;
    private final CandidateProfileService candidateProfileService;

    public ScoringDebugController(JobRepository jobRepository,
                                  ClaudeScorerService claudeScorerService,
                                  CandidateProfileService candidateProfileService) {
        this.jobRepository = jobRepository;
        this.claudeScorerService = claudeScorerService;
        this.candidateProfileService = candidateProfileService;
    }

    @PostMapping("/{id}/score")
    public FitResult scoreJob(@PathVariable Long id) {
        Job job = jobRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        return claudeScorerService.scoreJob(candidateProfileService.loadProfileText(), job);
    }
}
