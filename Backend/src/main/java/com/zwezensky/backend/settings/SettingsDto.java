package com.zwezensky.backend.settings;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.util.List;

public record SettingsDto(
        @NotNull @Min(1) Integer maxAgeHours,
        @NotNull List<@NotBlank String> titleKeywords,
        @NotNull List<@NotBlank String> excludedTitleWords,
        @NotNull List<@NotEmpty List<@NotBlank String>> requiredKeywordGroups,
        @NotNull List<@NotBlank String> remoteCountries,
        @NotNull List<@NotBlank String> localLocations,
        @NotNull List<@NotBlank String> excludedLocations,
        @NotNull @Min(0) Integer payFloor,
        @Email String digestTo,
        @NotNull @Min(1) Integer digestMaxJobs,
        @NotNull @Min(0) @Max(100) Integer digestMinScore) {

    public SettingsDto {
        titleKeywords = stripped(titleKeywords);
        excludedTitleWords = stripped(excludedTitleWords);
        requiredKeywordGroups = requiredKeywordGroups == null ? null
                : requiredKeywordGroups.stream().map(SettingsDto::stripped).toList();
        remoteCountries = stripped(remoteCountries);
        localLocations = stripped(localLocations);
        excludedLocations = stripped(excludedLocations);
        digestTo = digestTo == null || digestTo.isBlank() ? null : digestTo.strip();
    }

    // Null lists and words are kept, so validation reports them instead of a NullPointerException.
    private static List<String> stripped(List<String> words) {
        return words == null ? null : words.stream().map(word -> word == null ? null : word.strip()).toList();
    }
}
