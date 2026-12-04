package com.zwezensky.backend.scoring;

import com.anthropic.core.ObjectMappers;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.zwezensky.backend.scoring.FitAssessment.StackTier;
import com.zwezensky.backend.scoring.FitAssessment.Status;
import com.zwezensky.backend.scoring.FitAssessment.Type;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import tools.jackson.databind.json.JsonMapper;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class FitAssessmentTest {

    private static final String REQUIREMENT = """
            {"item": "Spring Boot services", "type": "REQUIRED", "status": "MET", "evidence": "Build Spring Boot services"}""";

    private final ObjectMapper sdkMapper = ObjectMappers.jsonMapper();

    @Test
    void parsesValidReply() throws Exception {
        FitAssessment assessment = parse(json("null", "[" + REQUIREMENT + "]", 2, 1, "\"Spring Boot on Postgres.\""));

        assertThat(assessment.excludeReason()).isEmpty();
        assertThat(assessment.requirements()).containsExactly(new FitAssessment.Requirement(
                "Spring Boot services", Type.REQUIRED, Status.MET, "Build Spring Boot services"));
        assertThat(assessment.niceToHaveBonus()).isEqualTo(2);
        assertThat(assessment.flagPenalty()).isEqualTo(1);
        assertThat(assessment.fit()).isEqualTo("Spring Boot on Postgres.");
    }

    @Test
    void allowsExcludedJobWithoutRequirements() throws Exception {
        FitAssessment assessment = parse(json("\"On-site in NYC\"", "[]", 0, 0, "\"Java backend.\""));

        assertThat(assessment.excludeReason()).contains("On-site in NYC");
        assertThat(assessment.requirements()).isEmpty();
    }

    // What JobScoringService stores must read back as the same assessment.
    @Test
    void roundTripsThroughStoredJson() {
        JsonMapper springMapper = JsonMapper.builder().build();
        FitAssessment assessment = TestAssessments.assessment().required(Status.PARTIAL, 2).preferred(Status.MISSING, 1)
                .excluded("On-site").bonus(1).build();

        String stored = springMapper.writeValueAsString(assessment);

        assertThat(stored).contains("\"requirements\"").contains("\"PARTIAL\"").contains("\"excludeReason\":\"On-site\"");
        assertThat(springMapper.readValue(stored, FitAssessment.class)).isEqualTo(assessment);
    }

    @Test
    void rejectsBlankEvidence() {
        String json = json("null", "[" + REQUIREMENT.replace("\"Build Spring Boot services\"", "\" \"") + "]", 0, 0, "\"f\"");

        assertThatThrownBy(() -> parse(json))
                .rootCause()
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("requirement evidence must not be blank");
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
            "null | [] | 0 | 0 | \"f\" | requirements must include at least one REQUIRED item",
            "null | [{\"item\": \"AWS\", \"type\": \"PREFERRED\", \"status\": \"MET\", \"evidence\": \"AWS a plus\"}] | 0 | 0 | \"f\" | requirements must include at least one REQUIRED item",
            "null | [REQ] | 6 | 0 | \"f\" | niceToHaveBonus must be 0-5, was 6",
            "null | [REQ] | 0 | -1 | \"f\" | flagPenalty must be 0-5, was -1",
            "null | [REQ] | 0 | 0 | \" \" | fit must not be blank",
            "\" \" | [REQ] | 0 | 0 | \"f\" | excludeReason must not be blank when set"
    })
    void rejectsInvalidValuesDuringParsing(String excludeReason, String requirements, int bonus, int penalty,
                                           String fit, String expectedMessage) {
        String json = json(excludeReason, requirements.replace("REQ", REQUIREMENT), bonus, penalty, fit);

        assertThatThrownBy(() -> parse(json))
                .rootCause()
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage(expectedMessage);
    }

    @Test
    void rejectsUnknownStatus() {
        String json = json("null", "[" + REQUIREMENT.replace("\"MET\"", "\"MOSTLY\"") + "]", 0, 0, "\"f\"");

        assertThatThrownBy(() -> parse(json)).isInstanceOf(Exception.class);
    }

    @Test
    void rejectsMissingStackTier() {
        String json = json("null", "[" + REQUIREMENT + "]", 0, 0, "\"f\"").replace("\"primaryStackTier\": \"NOT_APPLICABLE\", ", "");

        assertThatThrownBy(() -> parse(json))
                .rootCause()
                .isInstanceOf(NullPointerException.class)
                .hasMessage("primaryStackTier must not be null");
    }

    @Test
    void rejectsNullOptionalWhenBuiltInJava() {
        assertThatThrownBy(() -> new FitAssessment(null, List.of(), StackTier.NOT_APPLICABLE, false, false, false, 0, 0, "f", "w"))
                .isInstanceOf(NullPointerException.class);
    }

    @Test
    void copiesTheRequirementsList() {
        var requirements = new java.util.ArrayList<>(List.of(new FitAssessment.Requirement("Java", Type.REQUIRED, Status.MET, "Java")));
        FitAssessment assessment = new FitAssessment(Optional.empty(), requirements, StackTier.NOT_APPLICABLE, false, false, false, 0, 0, "f", "w");

        requirements.clear();

        assertThat(assessment.requirements()).hasSize(1);
    }

    private FitAssessment parse(String json) throws Exception {
        return sdkMapper.readValue(json, FitAssessment.class);
    }

    private static String json(String excludeReason, String requirements, int bonus, int penalty, String fit) {
        return """
                {"excludeReason": %s, "requirements": %s, "primaryStackTier": "NOT_APPLICABLE", "levelAboveTarget": false, "coreWorkMissing": false,
                 "payTopBelowTarget": false, "niceToHaveBonus": %d, "flagPenalty": %d, "fit": %s, "watch": "No pay listed."}
                """.formatted(excludeReason, requirements, bonus, penalty, fit);
    }
}
