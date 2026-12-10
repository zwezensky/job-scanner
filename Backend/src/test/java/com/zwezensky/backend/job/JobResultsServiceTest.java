package com.zwezensky.backend.job;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class JobResultsServiceTest {

    private static final Instant NOW = Instant.parse("2026-11-20T18:00:00Z");

    private final JobRepository jobRepository = mock(JobRepository.class);
    private final JobResultsService service = new JobResultsService(jobRepository, Clock.fixed(NOW, ZoneOffset.UTC));

    @Test
    void looksBackTheRequestedNumberOfRollingDays() {
        service.listRecentJobs(3);

        verify(jobRepository).findByCreatedAtGreaterThanEqualOrderByCreatedAtDesc(Instant.parse("2026-11-17T18:00:00Z"));
    }

    @Test
    void savesAndUnsavesAJob() {
        Job job = new Job(JobSource.GREENHOUSE, "1", "Acme", "Senior Designer", null, true, null, null, null, "https://example.com", null);
        when(jobRepository.findById(1L)).thenReturn(Optional.of(job));

        service.setSaved(1, true);
        assertThat(job.isSaved()).isTrue();

        service.setSaved(1, false);
        assertThat(job.isSaved()).isFalse();
    }

    @Test
    void rejectsSavingAnUnknownJob() {
        when(jobRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.setSaved(99, true))
                .isInstanceOfSatisfying(ResponseStatusException.class,
                        e -> assertThat(e.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND));
    }

    @Test
    void stripsNotesAndClearsBlankOnes() {
        Job job = new Job(JobSource.GREENHOUSE, "1", "Acme", "Senior Designer", null, true, null, null, null, "https://example.com", null);
        when(jobRepository.findById(1L)).thenReturn(Optional.of(job));

        service.setNotes(1, "  Ask Dana about the team  ");
        assertThat(job.getNotes()).isEqualTo("Ask Dana about the team");

        service.setNotes(1, "   ");
        assertThat(job.getNotes()).isNull();
    }
}
