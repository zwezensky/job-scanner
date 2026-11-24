package com.zwezensky.backend.filter;

import com.zwezensky.backend.job.Job;
import com.zwezensky.backend.job.JobSource;
import com.zwezensky.backend.settings.FilterSettings;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class RecencyFilterTest {

    private static final Instant NOW = Instant.parse("2026-11-16T12:00:00Z");

    private final RecencyFilter filter = new RecencyFilter(Clock.fixed(NOW, ZoneOffset.UTC));
    private final FilterSettings settings = new FilterSettings(Duration.ofHours(72), List.of(), List.of(),
            List.of(), List.of(), List.of(), List.of(), 0);

    @Test
    void acceptsJobPostedInsideWindow() {
        assertThat(filter.accepts(jobPostedAt(NOW.minus(Duration.ofHours(1))), settings)).isTrue();
    }

    @Test
    void acceptsJobPostedExactlyAtCutoff() {
        assertThat(filter.accepts(jobPostedAt(NOW.minus(Duration.ofHours(72))), settings)).isTrue();
    }

    @Test
    void rejectsJobPostedBeforeWindow() {
        assertThat(filter.accepts(jobPostedAt(NOW.minus(Duration.ofHours(73))), settings)).isFalse();
    }

    @Test
    void acceptsJobWithoutPostedDate() {
        assertThat(filter.accepts(jobPostedAt(null), settings)).isTrue();
    }

    private static Job jobPostedAt(Instant postedAt) {
        return new Job(JobSource.GREENHOUSE, "1", "Acme", "Senior Engineer", "Remote", true,
                null, null, postedAt, "https://example.com/1", null);
    }
}
