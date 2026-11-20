package com.zwezensky.backend.scoring;

import com.zwezensky.backend.job.Job;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
public class JobScoringService {

    private static final Logger log = LoggerFactory.getLogger(JobScoringService.class);
    private static final int MAX_ATTEMPTS = 2;

    private final ClaudeScorerService claudeScorerService;

    public JobScoringService(ClaudeScorerService claudeScorerService) {
        this.claudeScorerService = claudeScorerService;
    }

    public ScoringOutcome scoreJob(String profile, Job job) {
        String lastFailureReason = null;
        for (int attempt = 1; attempt <= MAX_ATTEMPTS; attempt++) {
            try {
                return new ScoringOutcome.Scored(claudeScorerService.scoreJob(profile, job));
            } catch (ScoringException e) {
                lastFailureReason = e.getMessage();
                log.warn("Scoring job {} failed on attempt {} of {}: {}",
                        job.getId(), attempt, MAX_ATTEMPTS, lastFailureReason);
            }
        }
        return new ScoringOutcome.NeedsReview(lastFailureReason);
    }
}
