package com.zwezensky.backend.scoring;

import com.fasterxml.jackson.annotation.JsonPropertyDescription;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Claude's labels for one job: facts, not a score. ScoreCalculator turns them into the score.
 * The components are in the order Claude should work, since the JSON is written in that order:
 * dealbreakers and requirements first, the fit and watch sentences last.
 * Invalid values fail here, during parsing, the same path as malformed JSON. Keep it to plain
 * components: an extra getter-style method would show up in the JSON schema sent to Claude.
 */
public record FitAssessment(
        @JsonPropertyDescription("A short reason if a profile dealbreaker is clearly hit; otherwise null")
        Optional<String> excludeReason,
        @JsonPropertyDescription("The requirements that decide whether the candidate could get and do this job")
        List<Requirement> requirements,
        @JsonPropertyDescription("The tier, from the profile's stack tiers, of the main language, framework, or tool the role's work is done in; NOT_APPLICABLE if the profile has no tiers, they don't apply to this role, or the posting doesn't say")
        StackTier primaryStackTier,
        @JsonPropertyDescription("True if the title is above the profile's target levels, or required years exceed the candidate's by 2 or more")
        boolean levelAboveTarget,
        @JsonPropertyDescription("True if the main thing this role exists to do is something the candidate lacks")
        boolean coreWorkMissing,
        @JsonPropertyDescription("True only if a pay range is given and its top is below the profile's target pay")
        boolean payTopBelowTarget,
        @JsonPropertyDescription("0-5 points for the profile's nice-to-haves this job offers")
        int niceToHaveBonus,
        @JsonPropertyDescription("0-5 points for the profile's flags this job raises")
        int flagPenalty,
        @JsonPropertyDescription("One sentence: the strongest reason to apply, specific to this posting")
        String fit,
        @JsonPropertyDescription("One sentence: the one thing most likely to get the candidate rejected or make the job a bad fit")
        String watch) {

    static final int MAX_ADJUSTMENT = 5;

    public FitAssessment {
        Objects.requireNonNull(excludeReason, "excludeReason must be Optional.empty(), not null");
        if (excludeReason.isPresent() && excludeReason.get().isBlank()) {
            throw new IllegalArgumentException("excludeReason must not be blank when set");
        }
        Objects.requireNonNull(requirements, "requirements must not be null");
        requirements = List.copyOf(requirements);
        if (excludeReason.isEmpty() && requirements.stream().noneMatch(requirement -> requirement.type() == Type.REQUIRED)) {
            throw new IllegalArgumentException("requirements must include at least one REQUIRED item");
        }
        Objects.requireNonNull(primaryStackTier, "primaryStackTier must not be null");
        requireAdjustment(niceToHaveBonus, "niceToHaveBonus");
        requireAdjustment(flagPenalty, "flagPenalty");
        requireText(fit, "fit");
        requireText(watch, "watch");
    }

    private static void requireAdjustment(int value, String fieldName) {
        if (value < 0 || value > MAX_ADJUSTMENT) {
            throw new IllegalArgumentException(fieldName + " must be 0-" + MAX_ADJUSTMENT + ", was " + value);
        }
    }

    static void requireText(String value, String fieldName) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(fieldName + " must not be blank");
        }
    }

    public record Requirement(
            @JsonPropertyDescription("The requirement, in a few words")
            String item,
            @JsonPropertyDescription("REQUIRED for must-haves and main responsibilities, PREFERRED for nice-to-haves")
            Type type,
            @JsonPropertyDescription("MET, PARTIAL, or MISSING, judged only from the profile")
            Status status,
            @JsonPropertyDescription("A quote of 10 words or fewer from the posting")
            String evidence) {

        public Requirement {
            requireText(item, "requirement item");
            Objects.requireNonNull(type, "requirement type must not be null");
            Objects.requireNonNull(status, "requirement status must not be null");
            requireText(evidence, "requirement evidence");
        }
    }

    public enum StackTier {
        FULL_MATCH,
        EASY_STRETCH,
        REAL_STRETCH,
        DEALBREAKER,
        NOT_APPLICABLE
    }

    public enum Type {
        REQUIRED,
        PREFERRED
    }

    public enum Status {
        MET,
        PARTIAL,
        MISSING
    }
}
