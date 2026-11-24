package com.zwezensky.backend.filter;

import com.zwezensky.backend.job.Job;
import com.zwezensky.backend.job.JobSource;
import com.zwezensky.backend.settings.FilterSettings;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.time.Duration;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class LocationFilterTest {

    private final LocationFilter filter = new LocationFilter();
    private final FilterSettings settings = settingsExcluding(List.of());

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
        assertThat(filter.accepts(jobAt(location, remote), settings)).isEqualTo(expected);
    }

    @Test
    void acceptsJobWithoutLocation() {
        assertThat(filter.accepts(jobAt(null, false), settings)).isTrue();
    }

    @Test
    void excludedLocationWinsOverEveryOtherRule() {
        FilterSettings excludingPuertoRico = settingsExcluding(List.of("puerto rico"));

        assertThat(filter.accepts(jobAt("Remote - US, Puerto Rico", true), excludingPuertoRico)).isFalse();
        assertThat(filter.accepts(jobAt("Remote - US", true), excludingPuertoRico)).isTrue();
    }

    private static FilterSettings settingsExcluding(List<String> excludedLocations) {
        return new FilterSettings(Duration.ofHours(72), List.of(), List.of(),
                List.of(),
                List.of("united states", "usa", "us"),
                List.of("colorado", "co", "denver", "boulder"),
                excludedLocations, 0);
    }

    private static Job jobAt(String location, boolean remote) {
        return new Job(JobSource.GREENHOUSE, "1", "Acme", "Senior Engineer", location, remote,
                null, null, null, "https://example.com/1", null);
    }
}
