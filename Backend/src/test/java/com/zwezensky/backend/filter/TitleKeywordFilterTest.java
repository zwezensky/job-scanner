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

class TitleKeywordFilterTest {

    private final TitleKeywordFilter filter = new TitleKeywordFilter();
    private final FilterSettings settings = settingsWith(
            List.of("senior", "staff", "principal"), List.of("manager", "director"));

    @ParameterizedTest
    @CsvSource({
            "Senior Software Engineer, true",
            "'Staff Engineer, Payments', true",
            "PRINCIPAL ENGINEER, true",
            "Software Engineer, false",
            "Staffing Coordinator, false",
            "Senior Engineering Manager, false",
            "Senior Sales Managers, false",
            "'Director, Staff Engineering', false"
    })
    void matchesWholeWordsIgnoringCase(String title, boolean expected) {
        assertThat(filter.accepts(jobTitled(title), settings)).isEqualTo(expected);
    }

    @Test
    void emptyListsLetEveryTitleThrough() {
        FilterSettings noRules = settingsWith(List.of(), List.of());

        assertThat(filter.accepts(jobTitled("Engineering Manager"), noRules)).isTrue();
    }

    private static FilterSettings settingsWith(List<String> keywords, List<String> excluded) {
        return new FilterSettings(Duration.ofHours(72), keywords, excluded,
                List.of(), List.of(), List.of(), List.of(), 0);
    }

    private static Job jobTitled(String title) {
        return new Job(JobSource.GREENHOUSE, "1", "Acme", title, "Remote", true,
                null, null, null, "https://example.com/1", null);
    }
}
