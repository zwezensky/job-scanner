package com.zwezensky.backend.scoring;

import com.anthropic.errors.AnthropicIoException;
import com.zwezensky.backend.BusinessDay;
import com.zwezensky.backend.job.Job;
import com.zwezensky.backend.job.JobRepository;
import com.zwezensky.backend.job.JobSource;
import com.zwezensky.backend.job.ScoringStatus;
import com.zwezensky.backend.settings.SettingsService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import tools.jackson.databind.json.JsonMapper;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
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
    private final SettingsService settingsService = mock(SettingsService.class);
    private final JobRepository jobRepository = mock(JobRepository.class);
    private final BusinessDay businessDay = mock(BusinessDay.class);

    @BeforeEach
    void setUp() {
        when(settingsService.loadProfileText()).thenReturn(Optional.of("profile"));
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
        when(settingsService.loadProfileText()).thenReturn(Optional.empty());

        ScoringSummary summary = serviceWithCap(50).scoreJobs(List.of(job("1"), job("2")));

        assertThat(summary).isEqualTo(new ScoringSummary(0, 0, 2));
        verify(claudeScorerService, never()).assessJob(any(), any());
    }

    @Test
    void rescoreReplacesResultOfScoredJob() {
        Job job = job("1");
        job.markScored(40, "{}", "old fit", "old watch", "old reason", NOW.minusSeconds(86_400));
        when(jobRepository.findById(1L)).thenReturn(Optional.of(job));
        when(claudeScorerService.assessJob(any(), any())).thenReturn(ASSESSMENT);

        serviceWithCap(50).rescoreJob(1L);

        assertThat(job.getScore()).isEqualTo(95);
        assertThat(job.getExcludeReason()).isNull();
        assertThat(job.getScoredAt()).isEqualTo(NOW);
        verify(jobRepository).save(job);
    }

    @Test
    void rescoreRejectsUnknownJob() {
        when(jobRepository.findById(1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> serviceWithCap(50).rescoreJob(1L))
                .isInstanceOfSatisfying(ResponseStatusException.class,
                        e -> assertThat(e.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND));
    }

    @Test
    void rescoreRespectsDailyJobCap() {
        when(jobRepository.findById(1L)).thenReturn(Optional.of(job("1")));
        when(jobRepository.countByScoredAtGreaterThanEqual(any())).thenReturn(50L);

        assertThatThrownBy(() -> serviceWithCap(50).rescoreJob(1L))
                .isInstanceOfSatisfying(ResponseStatusException.class,
                        e -> assertThat(e.getStatusCode()).isEqualTo(HttpStatus.TOO_MANY_REQUESTS));
        verify(claudeScorerService, never()).assessJob(any(), any());
    }

    @Test
    void rescoreReportsApiFailureAsUnavailable() {
        when(jobRepository.findById(1L)).thenReturn(Optional.of(job("1")));
        when(claudeScorerService.assessJob(any(), any())).thenThrow(new AnthropicIoException("connection refused"));

        assertThatThrownBy(() -> serviceWithCap(50).rescoreJob(1L))
                .isInstanceOfSatisfying(ResponseStatusException.class,
                        e -> assertThat(e.getStatusCode()).isEqualTo(HttpStatus.SERVICE_UNAVAILABLE));
    }

    private JobScoringService serviceWithCap(int dailyJobCap) {
        ScoringProperties properties = new ScoringProperties("claude-haiku-5-5", 4096, "low", dailyJobCap);
        return new JobScoringService(claudeScorerService, settingsService, jobRepository,
                properties, businessDay, Clock.fixed(NOW, ZoneOffset.UTC), JsonMapper.builder().build());
    }

    private static Job job(String externalId) {
        return new Job(JobSource.GREENHOUSE, externalId, "Acme", "Senior Java Engineer", "Remote", true,
                null, null, null, "https://example.com/" + externalId, "Spring Boot services.");
    }
}
