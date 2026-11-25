package com.zwezensky.backend.watchlist;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.util.Locale;

public record NewWatchlistCompanyDto(
        @NotNull BoardType boardType,
        @NotBlank @Size(max = 100) @Pattern(regexp = "[a-z0-9_-]+", message = "may only contain letters, digits, - and _")
        String boardSlug,
        @NotBlank @Size(max = 200) String companyName) {

    public NewWatchlistCompanyDto {
        boardSlug = boardSlug == null ? null : boardSlug.strip().toLowerCase(Locale.ROOT);
        companyName = companyName == null ? null : companyName.strip();
    }
}
