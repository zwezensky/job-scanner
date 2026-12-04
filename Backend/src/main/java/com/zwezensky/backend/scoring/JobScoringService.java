package com.zwezensky.backend.scoring;

import com.anthropic.errors.AnthropicException;
import com.zwezensky.backend.BusinessDay;
import com.zwezensky.backend.job.Job;
import com.zwezensky.backend.job.JobRepository;
import com.zwezensky.backend.job.ScoringStatus;
import com.zwezensky.backend.settings.SettingsService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import tools.jackson.databind.json.JsonMapper;

import java.time.Clock;
import java.util.List;
import java.util.Optional;

@Service
public class JobScoringService {

    private static final Logger log = LoggerFactory.getLogger(JobScoringService.class);
    private static final int MAX_ATTEMPTS = 2;

    private final ClaudeScorerService claudeScorerService;
    private final SettingsService settingsService;
    private final JobRepository jobRepository;
    private final ScoringProperties scoringProperties;
    private final BusinessDay businessDay;
    private final Clock clock;
    private final JsonMapper jsonMapper;

    public JobScoringService(ClaudeScorerService claudeScorerService,
                             SettingsService settingsService,
                             JobRepository jobRepository,
                             ScoringProperties scoringProperties,
                             BusinessDay businessDay,
                             Clock clock,
                             JsonMapper jsonMapper) {
        this.claudeScorerService = claudeScorerService;
        this.settingsService = settingsService;
        this.jobRepository = jobRepository;
        this.scoringProperties = scoringProperties;
        this.businessDay = businessDay;
        this.clock = clock;
        this.jsonMapper = jsonMapper;
    }

    public ScoringSummary scoreJobs(List<Job> jobs) {
        List<Job> unscoredJobs = jobs.stream()
                .filter(job -> job.getScoringStatus() == ScoringStatus.UNSCORED)
                .toList();
        if (unscoredJobs.isEmpty()) {
            return new ScoringSummary(0, 0, 0);
        }
        Optional<String> profileText = settingsService.loadProfileText();
        if (profileText.isEmpty()) {
            log.warn("Skipping scoring: no profile saved yet. Load one with PUT /api/profile");
            return new ScoringSummary(0, 0, unscoredJobs.size());
        }
        String profile = profileText.get();
        long jobsScoredToday = countJobsScoredToday();
        int scored = 0;
        int needsReview = 0;

        for (int index = 0; index < unscoredJobs.size(); index++) {
            Job job = unscoredJobs.get(index);
            if (jobsScoredToday >= scoringProperties.dailyJobCap()) {
                log.warn("Daily scoring cap of {} jobs reached; the rest wait for tomorrow",
                        scoringProperties.dailyJobCap());
                break;
            }
            try {
                ScoringStatus status = scoreAndSave(profile, job);
                jobsScoredToday++;
                log.info("Scored {} of {}: {} | {} -> {}", index + 1, unscoredJobs.size(), job.getCompany(), job.getTitle(),
                        status == ScoringStatus.SCORED ? job.getScore() : "needs review");
                if (status == ScoringStatus.SCORED) {
                    scored++;
                } else {
                    needsReview++;
                }
            } catch (AnthropicException e) {
                log.warn("Claude API unavailable, leaving the remaining jobs unscored: {}", e.getMessage());
                break;
            }
        }

        ScoringSummary summary = new ScoringSummary(scored, needsReview, unscoredJobs.size() - scored - needsReview);
        log.info("Scoring finished: {}", summary);
        return summary;
    }

    public Job rescoreJob(long jobId) {
        Job job = jobRepository.findById(jobId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "No job with id " + jobId));
        String profile = settingsService.loadProfileText()
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.CONFLICT,
                        "No profile saved yet. Load one with PUT /api/profile"));
        if (countJobsScoredToday() >= scoringProperties.dailyJobCap()) {
            throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS,
                    "Daily scoring cap of " + scoringProperties.dailyJobCap() + " jobs reached");
        }
        Integer previousScore = job.getScore();
        try {
            ScoringStatus status = scoreAndSave(profile, job);
            log.info("Rescored {} | {}: {} -> {}", job.getCompany(), job.getTitle(), previousScore,
                    status == ScoringStatus.SCORED ? job.getScore() : "needs review");
            return job;
        } catch (AnthropicException e) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Claude API unavailable: " + e.getMessage(), e);
        }
    }

    private long countJobsScoredToday() {
        return jobRepository.countByScoredAtGreaterThanEqual(businessDay.startOfToday());
    }

    private ScoringStatus scoreAndSave(String profile, Job job) {
        switch (assessWithRetry(profile, job)) {
            case ScoringOutcome.Scored(FitAssessment assessment) -> job.markScored(
                    ScoreCalculator.score(assessment),
                    toJson(assessment),
                    assessment.fit(),
                    assessment.watch(),
                    assessment.excludeReason().orElse(null),
                    clock.instant());
            case ScoringOutcome.NeedsReview(String failureReason) ->
                    job.markNeedsReview(failureReason, clock.instant());
        }
        jobRepository.save(job);
        return job.getScoringStatus();
    }

    private String toJson(FitAssessment assessment) {
        return jsonMapper.writeValueAsString(assessment);
    }

    private ScoringOutcome assessWithRetry(String profile, Job job) {
        String lastFailureReason = null;
        for (int attempt = 1; attempt <= MAX_ATTEMPTS; attempt++) {
            try {
                return new ScoringOutcome.Scored(claudeScorerService.assessJob(profile, job));
            } catch (ScoringException e) {
                lastFailureReason = e.getMessage();
                log.warn("Scoring job {} failed on attempt {} of {}: {}",
                        job.getId(), attempt, MAX_ATTEMPTS, lastFailureReason);
            }
        }
        return new ScoringOutcome.NeedsReview(lastFailureReason);
    }
}
