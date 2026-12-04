package com.zwezensky.backend.scoring;

import com.zwezensky.backend.scoring.FitAssessment.Requirement;
import com.zwezensky.backend.scoring.FitAssessment.StackTier;
import com.zwezensky.backend.scoring.FitAssessment.Status;
import com.zwezensky.backend.scoring.FitAssessment.Type;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** Builds assessments for tests; each test sets only the labels it's about. */
final class TestAssessments {

    private Optional<String> excludeReason = Optional.empty();
    private final List<Requirement> requirements = new ArrayList<>();
    private StackTier primaryStackTier = StackTier.NOT_APPLICABLE;
    private boolean levelAboveTarget;
    private boolean coreWorkMissing;
    private boolean payTopBelowTarget;
    private int niceToHaveBonus;
    private int flagPenalty;

    static TestAssessments assessment() {
        return new TestAssessments();
    }

    static FitAssessment allMet(int requiredItems) {
        return assessment().required(Status.MET, requiredItems).build();
    }

    TestAssessments required(Status status, int count) {
        for (int i = 0; i < count; i++) {
            requirements.add(new Requirement("Required " + status + " " + i, Type.REQUIRED, status, "from the posting"));
        }
        return this;
    }

    TestAssessments preferred(Status status, int count) {
        for (int i = 0; i < count; i++) {
            requirements.add(new Requirement("Preferred " + status + " " + i, Type.PREFERRED, status, "from the posting"));
        }
        return this;
    }

    TestAssessments excluded(String reason) { excludeReason = Optional.of(reason); return this; }
    TestAssessments stackTier(StackTier tier) { primaryStackTier = tier; return this; }
    TestAssessments levelAboveTarget() { levelAboveTarget = true; return this; }
    TestAssessments coreWorkMissing() { coreWorkMissing = true; return this; }
    TestAssessments payTopBelowTarget() { payTopBelowTarget = true; return this; }
    TestAssessments bonus(int points) { niceToHaveBonus = points; return this; }
    TestAssessments penalty(int points) { flagPenalty = points; return this; }

    FitAssessment build() {
        return new FitAssessment(excludeReason, requirements, primaryStackTier, levelAboveTarget, coreWorkMissing,
                payTopBelowTarget, niceToHaveBonus, flagPenalty, "Spring Boot on Postgres.", "No pay listed.");
    }
}
