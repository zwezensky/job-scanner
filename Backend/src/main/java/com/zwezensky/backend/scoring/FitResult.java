package com.zwezensky.backend.scoring;

import com.fasterxml.jackson.annotation.JsonPropertyDescription;

import java.util.Objects;
import java.util.Optional;

public record FitResult(
        @JsonPropertyDescription("How well this job fits the candidate, from 0 (no fit) to 100 (ideal fit)") int score,
        @JsonPropertyDescription("One sentence: the strongest reason this job is a good match") String fit,
        @JsonPropertyDescription("One sentence: the biggest concern or thing to check before applying") String watch,
        @JsonPropertyDescription("If the job clearly shouldn’t be considered (for example, on-site only or the wrong seniority), a short reason; otherwise null")
        Optional<String> excludeReason) {

    public FitResult {
        if (score < 0 || score > 100) {
            throw new IllegalArgumentException("score must be 0-100, was " + score);
        }
        requireText(fit, "fit");
        requireText(watch, "watch");
        Objects.requireNonNull(excludeReason, "excludeReason must be Optional.empty(), not null");
        if (excludeReason.isPresent() && excludeReason.get().isBlank()) {
            throw new IllegalArgumentException("excludeReason must not be blank when set");
        }
    }

    private static void requireText(String value, String fieldName) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(fieldName + " must not be blank");
        }
    }
}
