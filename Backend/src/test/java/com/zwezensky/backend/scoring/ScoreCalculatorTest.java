package com.zwezensky.backend.scoring;

import com.zwezensky.backend.scoring.FitAssessment.StackTier;
import com.zwezensky.backend.scoring.FitAssessment.Status;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.util.Comparator;
import java.util.List;
import java.util.Map;

import static com.zwezensky.backend.scoring.TestAssessments.assessment;
import static org.assertj.core.api.Assertions.assertThat;

class ScoreCalculatorTest {

    // base = 40 + 55 x (met + 0.5 x partial) / required, rounded
    @ParameterizedTest(name = "{0} met, {1} partial, {2} missing -> base {3}")
    @CsvSource({
            "6, 0, 0, 95",
            "5, 1, 0, 90",   // 40 + 55 x 5.5/6 = 90.4
            "4, 2, 0, 86",   // 40 + 55 x 5/6 = 85.8
            "3, 0, 3, 68",   // 40 + 55 x 3/6 = 67.5
            "0, 0, 2, 40"
    })
    void baseScoreGrowsWithCoverage(int met, int partial, int missing, int expectedBase) {
        FitAssessment assessment = assessment()
                .required(Status.MET, met)
                .required(Status.PARTIAL, partial)
                .required(Status.MISSING, missing)
                .build();

        assertThat(ScoreCalculator.baseScore(assessment)).isEqualTo(expectedBase);
    }

    @Test
    void partialCountsHalf() {
        // 2 met + 2 partial of 4: coverage 0.75, 40 + 41.25 = 81
        assertThat(ScoreCalculator.score(assessment().required(Status.MET, 2).required(Status.PARTIAL, 2).build()))
                .isEqualTo(81);
    }

    @Test
    void preferredItemsDontAffectTheScore() {
        FitAssessment withoutPreferred = assessment().required(Status.MET, 3).build();
        FitAssessment withMissingPreferred = assessment().required(Status.MET, 3).preferred(Status.MISSING, 4).build();

        assertThat(ScoreCalculator.score(withMissingPreferred)).isEqualTo(ScoreCalculator.score(withoutPreferred));
    }

    @Test
    void addsBonusAndSubtractsPenalty() {
        // base 81, + 4 - 1
        assertThat(ScoreCalculator.score(assessment().required(Status.MET, 2).required(Status.PARTIAL, 2)
                .bonus(4).penalty(1).build())).isEqualTo(84);
    }

    @Test
    void neverGoesAbove100() {
        assertThat(ScoreCalculator.score(assessment().required(Status.MET, 4).bonus(5).build())).isEqualTo(100);
    }

    @ParameterizedTest(name = "{0} missing of 8 -> capped at {1}")
    @CsvSource({
            "1, 75",
            "2, 60",
            "3, 45",
            "5, 45"
    })
    void capsByMissingRequiredItems(int missing, int cap) {
        FitAssessment assessment = assessment().required(Status.MET, 8 - missing).required(Status.MISSING, missing).bonus(5).build();

        assertThat(ScoreCalculator.score(assessment)).isLessThanOrEqualTo(cap);
        assertThat(ScoreCalculator.lowestCap(assessment)).isEqualTo(cap);
    }

    @Test
    void oneMissingOfEightIsCappedAt75() {
        // base 40 + 55 x 7/8 = 88, + 5 bonus = 93, capped at 75
        assertThat(ScoreCalculator.score(assessment().required(Status.MET, 7).required(Status.MISSING, 1).bonus(5).build()))
                .isEqualTo(75);
    }

    @Test
    void appliesEachFlagCap() {
        assertThat(ScoreCalculator.score(assessment().required(Status.MET, 4).coreWorkMissing().build())).isEqualTo(35);
        assertThat(ScoreCalculator.score(assessment().required(Status.MET, 4).levelAboveTarget().build())).isEqualTo(55);
        assertThat(ScoreCalculator.score(assessment().required(Status.MET, 4).payTopBelowTarget().build())).isEqualTo(70);
    }

    @ParameterizedTest
    @CsvSource({
            "FULL_MATCH, 95",
            "EASY_STRETCH, 95",
            "NOT_APPLICABLE, 95",
            "REAL_STRETCH, 60",
            "DEALBREAKER, 24"
    })
    void capsByStackTier(StackTier tier, int expectedScore) {
        assertThat(ScoreCalculator.score(assessment().required(Status.MET, 4).stackTier(tier).build()))
                .isEqualTo(expectedScore);
    }

    // One missing item scores 75 either way; a real-stretch stack pulls it down to 60.
    @Test
    void realStretchStackScoresBelowSameGapOnFullMatchStack() {
        FitAssessment fullMatch = assessment().required(Status.MET, 5).required(Status.MISSING, 1)
                .stackTier(StackTier.FULL_MATCH).build();
        FitAssessment realStretch = assessment().required(Status.MET, 5).required(Status.MISSING, 1)
                .stackTier(StackTier.REAL_STRETCH).build();

        assertThat(ScoreCalculator.score(fullMatch)).isEqualTo(75);
        assertThat(ScoreCalculator.score(realStretch)).isEqualTo(60);
    }

    @Test
    void lowestCapWins() {
        FitAssessment assessment = assessment().required(Status.MET, 5).required(Status.MISSING, 1)
                .payTopBelowTarget().levelAboveTarget().build();

        assertThat(ScoreCalculator.score(assessment)).isEqualTo(55);
    }

    @Test
    void excludedJobsScoreBelow25() {
        assertThat(ScoreCalculator.score(assessment().excluded("On-site in NYC").required(Status.MET, 4).build()))
                .isEqualTo(24);
        assertThat(ScoreCalculator.score(assessment().excluded("Requires active TS/SCI").build())).isEqualTo(24);
    }

    @Test
    void ranksRealisticJobsInTheExpectedOrder() {
        Map<String, FitAssessment> jobs = Map.of(
                "Spring Boot + Angular, payments, all met", assessment()
                        .required(Status.MET, 5).required(Status.PARTIAL, 1).bonus(4).build(),
                "Java backend, Kafka missing", assessment()
                        .required(Status.MET, 5).required(Status.MISSING, 1).build(),
                "React frontend, Jest and Playwright missing, fast-paced", assessment()
                        .required(Status.MET, 3).required(Status.PARTIAL, 1).required(Status.MISSING, 2).penalty(3).build(),
                "Staff platform role, Kubernetes and Terraform core", assessment()
                        .required(Status.MET, 2).required(Status.MISSING, 4).coreWorkMissing().levelAboveTarget().build(),
                "On-site in Austin", assessment().excluded("On-site in Austin").build());

        List<String> ranked = jobs.entrySet().stream()
                .sorted(Comparator.comparingInt((Map.Entry<String, FitAssessment> job) -> ScoreCalculator.score(job.getValue())).reversed())
                .map(Map.Entry::getKey)
                .toList();

        assertThat(ranked).containsExactly(
                "Spring Boot + Angular, payments, all met",
                "Java backend, Kafka missing",
                "React frontend, Jest and Playwright missing, fast-paced",
                "Staff platform role, Kubernetes and Terraform core",
                "On-site in Austin");
    }
}
