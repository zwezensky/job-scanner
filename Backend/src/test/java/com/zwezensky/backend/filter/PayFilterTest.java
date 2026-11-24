package com.zwezensky.backend.filter;

import com.zwezensky.backend.job.Job;
import com.zwezensky.backend.job.JobSource;
import com.zwezensky.backend.settings.FilterSettings;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.time.Duration;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class PayFilterTest {

    private final PayFilter filter = new PayFilter();
    private final FilterSettings settings = new FilterSettings(Duration.ofHours(72), List.of(), List.of(),
            List.of(), List.of(), List.of(), List.of(), 170_000);

    @ParameterizedTest
    @CsvSource(nullValues = "NULL", value = {
            "150000, 200000, true",
            "120000, 170000, true",
            "120000, 169999, false",
            "NULL, 160000, false",
            "NULL, NULL, true",
            "150000, NULL, true"
    })
    void comparesTopOfRangeToFloor(Integer payMin, Integer payMax, boolean expected) {
        assertThat(filter.accepts(jobPaying(payMin, payMax), settings)).isEqualTo(expected);
    }

    private static Job jobPaying(Integer payMin, Integer payMax) {
        return new Job(JobSource.GREENHOUSE, "1", "Acme", "Senior Engineer", "Remote", true,
                payMin, payMax, null, "https://example.com/1", null);
    }
}
