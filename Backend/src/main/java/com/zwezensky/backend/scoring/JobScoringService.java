package com.zwezensky.backend.scoring;

import com.zwezensky.backend.job.Job;
import com.zwezensky.backend.job.JobRepository;
import com.zwezensky.backend.job.ScoringStatus;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.time.Clock;

@Service
public class JobScoringService {

    private static final Logger log = LoggerFactory.getLogger(JobScoringService.class);
    private static final int MAX_ATTEMPTS = 2;

    private final ClaudeScorerService claudeScorerService;
    private final JobRepository jobRepository;
    private final Clock clock;

    public JobScoringService(ClaudeScorerService claudeScorerService, JobRepository jobRepository, Clock clock) {
        this.claudeScorerService = claudeScorerService;
        this.jobRepository = jobRepository;
        this.clock = clock;
    }

    public void scoreAndSave(String profile, Job job) {
        if (job.getScoringStatus() != ScoringStatus.UNSCORED) {
            return;
        }
        switch (scoreWithRetry(profile, job)) {
            case ScoringOutcome.Scored(FitResult fitResult) -> job.markScored(
                    fitResult.score(),
                    fitResult.fit(),
                    fitResult.watch(),
                    fitResult.excludeReason().orElse(null),
                    clock.instant());
            case ScoringOutcome.NeedsReview(String failureReason) ->
                    job.markNeedsReview(failureReason, clock.instant());
        }
        jobRepository.save(job);
    }

    private ScoringOutcome scoreWithRetry(String profile, Job job) {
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
