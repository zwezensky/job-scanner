package com.zwezensky.backend.filter;

import com.zwezensky.backend.job.Job;
import com.zwezensky.backend.job.JobSource;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.time.Duration;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class LocationFilterTest {

    private final LocationFilter filter = filterExcluding(List.of());

    // Location strings taken from real Greenhouse boards.
    @ParameterizedTest
    @CsvSource({
            "'Remote, US', true, true",
            "'Remote- US', true, true",
            "'Remote - USA', true, true",
            "'Remote, United States', true, true",
            "US-Remote, true, true",
            "Remote, true, true",
            "'Remote - US or Canada', true, true",
            "United States, false, true",
            "USA, false, true",
            "'Denver, CO', false, true",
            "'Boulder, Colorado', false, true",
            "'Remote - Canada', true, false",
            "'San Francisco, CA', false, false",
            "'San Francisco, United States', false, false",
            "'Dublin, Ireland', false, false",
            "Canada, false, false"
    })
    void acceptsRemoteUsAndColorado(String location, boolean remote, boolean expected) {
        assertThat(filter.accepts(jobAt(location, remote))).isEqualTo(expected);
    }

    @Test
    void acceptsJobWithoutLocation() {
        assertThat(filter.accepts(jobAt(null, false))).isTrue();
    }

    @Test
    void excludedLocationWinsOverEveryOtherRule() {
        LocationFilter excludingPuertoRico = filterExcluding(List.of("puerto rico"));

        assertThat(excludingPuertoRico.accepts(jobAt("Remote - US, Puerto Rico", true))).isFalse();
        assertThat(excludingPuertoRico.accepts(jobAt("Remote - US", true))).isTrue();
    }

    private static LocationFilter filterExcluding(List<String> excludedLocations) {
        return new LocationFilter(new FilterProperties(Duration.ofHours(72), List.of(), List.of(),
                List.of(),
                List.of("united states", "usa", "us"),
                List.of("colorado", "co", "denver", "boulder"),
                excludedLocations, 0));
    }

    private static Job jobAt(String location, boolean remote) {
        return new Job(JobSource.GREENHOUSE, "1", "Acme", "Senior Engineer", location, remote,
                null, null, null, "https://example.com/1", null);
    }
}
