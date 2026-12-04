package com.zwezensky.backend.scoring;

import com.zwezensky.backend.scoring.FitAssessment.StackTier;
import com.zwezensky.backend.scoring.FitAssessment.Status;
import com.zwezensky.backend.scoring.FitAssessment.Type;

import java.util.stream.IntStream;

/**
 * Turns Claude's labels into a 0-100 score. Claude is good at reading a posting and labeling
 * each requirement; code is better at weighing them, never skips a cap, and gives the same
 * score for the same labels every time.
 *
 * Bands: 85-100 apply today, 70-84 strong fit, 50-69 possible fit, 25-49 weak fit, below 25 not a fit.
 */
public final class ScoreCalculator {

    private static final int BASE_FLOOR = 40;
    private static final int COVERAGE_WEIGHT = 55;
    private static final double PARTIAL_CREDIT = 0.5;

    private static final int EXCLUDED_CAP = 24;
    private static final int CORE_WORK_MISSING_CAP = 35;
    private static final int THREE_OR_MORE_MISSING_CAP = 45;
    private static final int LEVEL_ABOVE_TARGET_CAP = 55;
    private static final int TWO_MISSING_CAP = 60;
    private static final int REAL_STRETCH_CAP = 60;
    private static final int PAY_BELOW_TARGET_CAP = 70;
    private static final int ONE_MISSING_CAP = 75;

    private ScoreCalculator() {
    }

    public static int score(FitAssessment assessment) {
        int adjusted = baseScore(assessment) + assessment.niceToHaveBonus() - assessment.flagPenalty();
        int capped = Math.min(adjusted, lowestCap(assessment));
        return Math.clamp(capped, 0, 100);
    }

    // coverage = (met + half of partial) / required items. An excluded job with no checklist counts as no coverage.
    static int baseScore(FitAssessment assessment) {
        long requiredItems = requiredItems(assessment);
        if (requiredItems == 0) {
            return BASE_FLOOR;
        }
        double coverage = (requiredItems(assessment, Status.MET)
                + PARTIAL_CREDIT * requiredItems(assessment, Status.PARTIAL)) / requiredItems;
        return (int) Math.round(BASE_FLOOR + COVERAGE_WEIGHT * coverage);
    }

    static int lowestCap(FitAssessment assessment) {
        long missing = requiredItems(assessment, Status.MISSING);
        return IntStream.of(
                        isExcluded(assessment) ? EXCLUDED_CAP : 100,
                        assessment.coreWorkMissing() ? CORE_WORK_MISSING_CAP : 100,
                        missing >= 3 ? THREE_OR_MORE_MISSING_CAP : 100,
                        assessment.levelAboveTarget() ? LEVEL_ABOVE_TARGET_CAP : 100,
                        missing == 2 ? TWO_MISSING_CAP : 100,
                        assessment.primaryStackTier() == StackTier.REAL_STRETCH ? REAL_STRETCH_CAP : 100,
                        assessment.payTopBelowTarget() ? PAY_BELOW_TARGET_CAP : 100,
                        missing == 1 ? ONE_MISSING_CAP : 100)
                .min()
                .getAsInt();
    }

    private static boolean isExcluded(FitAssessment assessment) {
        return assessment.excludeReason().isPresent() || assessment.primaryStackTier() == StackTier.DEALBREAKER;
    }

    private static long requiredItems(FitAssessment assessment) {
        return assessment.requirements().stream()
                .filter(requirement -> requirement.type() == Type.REQUIRED)
                .count();
    }

    private static long requiredItems(FitAssessment assessment, Status status) {
        return assessment.requirements().stream()
                .filter(requirement -> requirement.type() == Type.REQUIRED && requirement.status() == status)
                .count();
    }
}
