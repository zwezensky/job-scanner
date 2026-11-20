package com.zwezensky.backend.scoring;

import com.zwezensky.backend.job.Job;
import com.zwezensky.backend.job.JobRepository;
import com.zwezensky.backend.job.ScoringStatus;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.List;

// Temporary: scores one stored job by hand. Removed in 6g, once scoring runs in the pipeline.
@RestController
@RequestMapping("/api/jobs")
public class ScoringDebugController {

    private final JobRepository jobRepository;
    private final JobScoringService jobScoringService;
    private final CandidateProfileService candidateProfileService;

    public ScoringDebugController(JobRepository jobRepository,
                                  JobScoringService jobScoringService,
                                  CandidateProfileService candidateProfileService) {
        this.jobRepository = jobRepository;
        this.jobScoringService = jobScoringService;
        this.candidateProfileService = candidateProfileService;
    }

    @PostMapping("/{id}/score")
    public StoredScore scoreJob(@PathVariable Long id) {
        Job job = jobRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        jobScoringService.scoreJobs(candidateProfileService.loadProfileText(), List.of(job));
        return StoredScore.from(job);
    }

    public record StoredScore(Long id, ScoringStatus scoringStatus, Integer score, String fit, String watch,
                              String excludeReason, String scoringFailure, Instant scoredAt) {
        static StoredScore from(Job job) {
            return new StoredScore(job.getId(), job.getScoringStatus(), job.getScore(), job.getFit(),
                    job.getWatch(), job.getExcludeReason(), job.getScoringFailure(), job.getScoredAt());
        }
    }
}
