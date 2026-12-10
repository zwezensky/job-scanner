package com.zwezensky.backend.filter;

import com.zwezensky.backend.job.Job;
import com.zwezensky.backend.job.JobSource;
import com.zwezensky.backend.settings.FilterSettings;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;

import java.time.Duration;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class RequiredKeywordFilterTest {

    private final RequiredKeywordFilter filter = new RequiredKeywordFilter();
    private final FilterSettings javaAndFrontend = settingsWith(
            List.of(List.of("java", "c#"), List.of("react", "angular")));

    @ParameterizedTest
    @CsvSource({
            "'We use Java and React.', true",
            "'Our stack: C#, .NET, and Angular 17.', true",
            "'C# services with a React front end', true",
            "'JAVA / ANGULAR', true",
            "'JavaScript and React', false",
            "'Java and Spring Boot', false",
            "'React and TypeScript', false",
            "'Python and Django', false"
    })
    void needsAMatchFromEveryGroup(String description, boolean expected) {
        assertThat(filter.accepts(job("Senior Engineer", description), javaAndFrontend)).isEqualTo(expected);
    }

    @Test
    void singleGroupNeedsAnyOneOfItsWords() {
        FilterSettings designTools = settingsWith(List.of(List.of("figma", "sketch")));

        assertThat(filter.accepts(job("Senior Product Designer", "Daily work in Figma."), designTools)).isTrue();
        assertThat(filter.accepts(job("Senior Product Designer", "Daily work in Photoshop."), designTools)).isFalse();
    }

    @Test
    void searchesTitleToo() {
        assertThat(filter.accepts(job("Senior Java Engineer", "Build UIs in React."), javaAndFrontend)).isTrue();
    }

    @Test
    void acceptsJobWithoutDescription() {
        assertThat(filter.accepts(job("Senior Engineer", null), javaAndFrontend)).isTrue();
    }

    @Test
    void noGroupsAndBlankGroupsRequireNothing() {
        assertThat(filter.accepts(job("Senior Engineer", "Python"), settingsWith(List.of()))).isTrue();
        assertThat(filter.accepts(job("Senior Engineer", "Python"), settingsWith(List.of(List.of(" "))))).isTrue();
    }

    @ParameterizedTest
    @EnumSource(value = JobSource.class, names = {"GREENHOUSE", "LEVER", "ASHBY"})
    void watchlistJobsSkipTheCheck(JobSource source) {
        Job noLanguageNamed = job(source, "Sr. Software Engineer", "Modern full-stack frameworks.");

        assertThat(filter.accepts(noLanguageNamed, javaAndFrontend)).isTrue();
    }

    @Test
    void discoveryJobsStillNeedTheKeywords() {
        Job noLanguageNamed = job(JobSource.HIREBASE, "Sr. Software Engineer", "Modern full-stack frameworks.");

        assertThat(filter.accepts(noLanguageNamed, javaAndFrontend)).isFalse();
    }

    private static FilterSettings settingsWith(List<List<String>> groups) {
        return new FilterSettings(Duration.ofHours(72), List.of(), List.of(),
                groups, List.of(), List.of(), List.of(), 0);
    }

    private static Job job(String title, String description) {
        return job(JobSource.HIREBASE, title, description);
    }

    private static Job job(JobSource source, String title, String description) {
        return new Job(source, "1", "Acme", title, "Remote", true,
                null, null, null, "https://example.com/1", description);
    }
}
