package com.zwezensky.backend.filter;

import com.zwezensky.backend.job.Job;
import com.zwezensky.backend.job.JobSource;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.time.Duration;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class RequiredKeywordFilterTest {

    private final RequiredKeywordFilter javaAndFrontend = filterWith(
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
        assertThat(javaAndFrontend.accepts(job("Senior Engineer", description))).isEqualTo(expected);
    }

    @Test
    void singleGroupNeedsAnyOneOfItsWords() {
        RequiredKeywordFilter designTools = filterWith(List.of(List.of("figma", "sketch")));

        assertThat(designTools.accepts(job("Senior Product Designer", "Daily work in Figma."))).isTrue();
        assertThat(designTools.accepts(job("Senior Product Designer", "Daily work in Photoshop."))).isFalse();
    }

    @Test
    void searchesTitleToo() {
        assertThat(javaAndFrontend.accepts(job("Senior Java Engineer", "Build UIs in React."))).isTrue();
    }

    @Test
    void acceptsJobWithoutDescription() {
        assertThat(javaAndFrontend.accepts(job("Senior Engineer", null))).isTrue();
    }

    @Test
    void noGroupsAndBlankGroupsRequireNothing() {
        assertThat(filterWith(List.of()).accepts(job("Senior Engineer", "Python"))).isTrue();
        assertThat(filterWith(List.of(List.of(" "))).accepts(job("Senior Engineer", "Python"))).isTrue();
    }

    private static RequiredKeywordFilter filterWith(List<List<String>> groups) {
        return new RequiredKeywordFilter(new FilterProperties(Duration.ofHours(72), List.of(), List.of(),
                groups, List.of(), List.of(), List.of(), 0));
    }

    private static Job job(String title, String description) {
        return new Job(JobSource.GREENHOUSE, "1", "Acme", title, "Remote", true,
                null, null, null, "https://example.com/1", description);
    }
}
