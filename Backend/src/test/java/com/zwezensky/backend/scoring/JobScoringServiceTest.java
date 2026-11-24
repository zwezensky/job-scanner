package com.zwezensky.backend.scoring;

import com.anthropic.errors.AnthropicIoException;
import com.zwezensky.backend.BusinessDay;
import com.zwezensky.backend.job.Job;
import com.zwezensky.backend.job.JobRepository;
import com.zwezensky.backend.job.JobSource;
import com.zwezensky.backend.job.ScoringStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class JobScoringServiceTest {

    private static final Instant NOW = Instant.parse("2026-11-20T18:00:00Z");
    private static final FitAssessment ASSESSMENT = TestAssessments.allMet(2);

    private final ClaudeScorerService claudeScorerService = mock(ClaudeScorerService.class);
    private final CandidateProfileService candidateProfileService = mock(CandidateProfileService.class);
    private final JobRepository jobRepository = mock(JobRepository.class);
    private final BusinessDay businessDay = mock(BusinessDay.class);

    @BeforeEach
    void setUp() {
        when(candidateProfileService.loadProfileText()).thenReturn("profile");
        when(businessDay.startOfToday()).thenReturn(NOW.minusSeconds(3600));
    }

    @Test
    void scoresAndSavesUnscoredJob() {
        when(claudeScorerService.assessJob(any(), any())).thenReturn(ASSESSMENT);
        Job job = job("1");

        ScoringSummary summary = serviceWithCap(50).scoreJobs(List.of(job));

        assertThat(summary).isEqualTo(new ScoringSummary(1, 0, 0));
        assertThat(job.getScoringStatus()).isEqualTo(ScoringStatus.SCORED);
        assertThat(job.getScore()).isEqualTo(95);
        assertThat(job.getAssessment()).contains("\"requirements\"").contains("\"MET\"");
        assertThat(job.getScoredAt()).isEqualTo(NOW);
        verify(jobRepository).save(job);
    }

    @Test
    void retriesOnceAfterUnusableReply() {
        when(claudeScorerService.assessJob(any(), any()))
                .thenThrow(new ScoringException("cut off"))
                .thenReturn(ASSESSMENT);
        Job job = job("1");

        serviceWithCap(50).scoreJobs(List.of(job));

        assertThat(job.getScoringStatus()).isEqualTo(ScoringStatus.SCORED);
        verify(claudeScorerService, times(2)).assessJob(any(), any());
    }

    @Test
    void marksNeedsReviewAfterTwoUnusableReplies() {
        when(claudeScorerService.assessJob(any(), any()))
                .thenThrow(new ScoringException("first"))
                .thenThrow(new ScoringException("second"));
        Job job = job("1");

        ScoringSummary summary = serviceWithCap(50).scoreJobs(List.of(job));

        assertThat(summary).isEqualTo(new ScoringSummary(0, 1, 0));
        assertThat(job.getScoringStatus()).isEqualTo(ScoringStatus.NEEDS_REVIEW);
        assertThat(job.getScoringFailure()).isEqualTo("second");
        verify(claudeScorerService, times(2)).assessJob(any(), any());
    }

    @Test
    void skipsJobsAlreadyScored() {
        Job alreadyScored = job("1");
        alreadyScored.markScored(70, "{}", "f", "w", null, NOW);
        Job needsReview = job("2");
        needsReview.markNeedsReview("bad", NOW);

        ScoringSummary summary = serviceWithCap(50).scoreJobs(List.of(alreadyScored, needsReview));

        assertThat(summary).isEqualTo(new ScoringSummary(0, 0, 0));
        verify(claudeScorerService, never()).assessJob(any(), any());
    }

    @Test
    void stopsAtDailyJobCap() {
        when(jobRepository.countByScoredAtGreaterThanEqual(any())).thenReturn(48L);
        when(claudeScorerService.assessJob(any(), any())).thenReturn(ASSESSMENT);
        List<Job> jobs = List.of(job("1"), job("2"), job("3"));

        ScoringSummary summary = serviceWithCap(50).scoreJobs(jobs);

        assertThat(summary).isEqualTo(new ScoringSummary(2, 0, 1));
        assertThat(jobs.get(2).getScoringStatus()).isEqualTo(ScoringStatus.UNSCORED);
        verify(claudeScorerService, times(2)).assessJob(any(), any());
    }

    @Test
    void stopsAndLeavesJobsUnscoredWhenApiFails() {
        when(claudeScorerService.assessJob(any(), any()))
                .thenReturn(ASSESSMENT)
                .thenThrow(new AnthropicIoException("connection refused"));
        List<Job> jobs = List.of(job("1"), job("2"), job("3"));

        ScoringSummary summary = serviceWithCap(50).scoreJobs(jobs);

        assertThat(summary).isEqualTo(new ScoringSummary(1, 0, 2));
        assertThat(jobs).extracting(Job::getScoringStatus)
                .containsExactly(ScoringStatus.SCORED, ScoringStatus.UNSCORED, ScoringStatus.UNSCORED);
        verify(claudeScorerService, times(2)).assessJob(any(), any());
    }

    @Test
    void leavesJobsUnscoredWhenProfileIsMissing() {
        when(candidateProfileService.loadProfileText()).thenThrow(new IllegalStateException("Profile file not found"));

        ScoringSummary summary = serviceWithCap(50).scoreJobs(List.of(job("1"), job("2")));

        assertThat(summary).isEqualTo(new ScoringSummary(0, 0, 2));
        verify(claudeScorerService, never()).assessJob(any(), any());
    }

    private JobScoringService serviceWithCap(int dailyJobCap) {
        ScoringProperties properties = new ScoringProperties("claude-haiku-5-5", 4096, "low", dailyJobCap, Path.of("profile.md"));
        return new JobScoringService(claudeScorerService, candidateProfileService, jobRepository,
                properties, businessDay, Clock.fixed(NOW, ZoneOffset.UTC), JsonMapper.builder().build());
    }

    private static Job job(String externalId) {
        return new Job(JobSource.GREENHOUSE, externalId, "Acme", "Senior Java Engineer", "Remote", true,
                null, null, null, "https://example.com/" + externalId, "Spring Boot services.");
    }
}
