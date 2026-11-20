package com.zwezensky.backend.scoring;

import java.util.Objects;

public sealed interface ScoringOutcome {

    record Scored(FitResult fitResult) implements ScoringOutcome {
        public Scored {
            Objects.requireNonNull(fitResult, "fitResult");
        }
    }

    record NeedsReview(String failureReason) implements ScoringOutcome {
        public NeedsReview {
            Objects.requireNonNull(failureReason, "failureReason");
        }
    }
}
