package com.zwezensky.backend.job;

import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

class JobResultsServiceTest {

    private static final Instant NOW = Instant.parse("2026-11-20T18:00:00Z");

    private final JobRepository jobRepository = mock(JobRepository.class);
    private final JobResultsService service = new JobResultsService(jobRepository, Clock.fixed(NOW, ZoneOffset.UTC));

    @Test
    void looksBackTheRequestedNumberOfRollingDays() {
        service.listRecentJobs(3);

        verify(jobRepository).findByCreatedAtGreaterThanEqualOrderByCreatedAtDesc(Instant.parse("2026-11-17T18:00:00Z"));
    }
}
