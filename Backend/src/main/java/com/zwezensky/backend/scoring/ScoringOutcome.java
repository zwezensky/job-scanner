package com.zwezensky.backend.scoring;

import java.util.Objects;

public sealed interface ScoringOutcome {

    record Scored(FitAssessment assessment) implements ScoringOutcome {
        public Scored {
            Objects.requireNonNull(assessment, "assessment");
        }
    }

    record NeedsReview(String failureReason) implements ScoringOutcome {
        public NeedsReview {
            Objects.requireNonNull(failureReason, "failureReason");
        }
    }
}
