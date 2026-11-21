package com.zwezensky.backend.scoring;

import com.anthropic.core.ObjectMappers;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class FitResultTest {

    private final ObjectMapper sdkMapper = ObjectMappers.jsonMapper();

    @Test
    void parsesValidReply() throws Exception {
        FitResult fitResult = parse("""
                {"score": 82, "fit": "Spring Boot on Postgres.", "watch": "No pay listed.", "excludeReason": null}
                """);

        assertThat(fitResult).isEqualTo(new FitResult(82, "Spring Boot on Postgres.", "No pay listed.", Optional.empty()));
    }

    @Test
    void parsesExcludeReason() throws Exception {
        FitResult fitResult = parse("""
                {"score": 10, "fit": "Java backend.", "watch": "On-site.", "excludeReason": "On-site in NYC"}
                """);

        assertThat(fitResult.excludeReason()).contains("On-site in NYC");
    }

    @Test
    void treatsMissingExcludeReasonAsEmpty() throws Exception {
        FitResult fitResult = parse("""
                {"score": 60, "fit": "Java backend.", "watch": "Kotlin heavy."}
                """);

        assertThat(fitResult.excludeReason()).isEmpty();
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
            "{\"score\": 101, \"fit\": \"f\", \"watch\": \"w\", \"excludeReason\": null} | score must be 0-100, was 101",
            "{\"score\": -1, \"fit\": \"f\", \"watch\": \"w\", \"excludeReason\": null}  | score must be 0-100, was -1",
            "{\"score\": 50, \"fit\": \"  \", \"watch\": \"w\", \"excludeReason\": null} | fit must not be blank",
            "{\"score\": 50, \"fit\": \"f\", \"watch\": \"\", \"excludeReason\": null}   | watch must not be blank",
            "{\"score\": 50, \"fit\": \"f\", \"watch\": \"w\", \"excludeReason\": \" \"}  | excludeReason must not be blank when set"
    })
    void rejectsInvalidValuesDuringParsing(String json, String expectedMessage) {
        assertThatThrownBy(() -> parse(json))
                .rootCause()
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage(expectedMessage);
    }

    @Test
    void rejectsWrongType() {
        assertThatThrownBy(() -> parse("""
                {"score": "high", "fit": "f", "watch": "w", "excludeReason": null}
                """)).isInstanceOf(Exception.class);
    }

    @Test
    void rejectsNullOptionalWhenBuiltInJava() {
        assertThatThrownBy(() -> new FitResult(50, "f", "w", null))
                .isInstanceOf(NullPointerException.class);
    }

    private FitResult parse(String json) throws Exception {
        return sdkMapper.readValue(json, FitResult.class);
    }
}
