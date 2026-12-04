package com.zwezensky.backend.source;

import com.zwezensky.backend.watchlist.BoardType;

import java.net.URI;
import java.net.URISyntaxException;
import java.util.Locale;
import java.util.Optional;

/**
 * A posting link on a job board's own domain, such as jobs.lever.co/{board}/{posting}.
 * Links on a company's own careers site aren't recognized, even when the board hosts the job.
 * The board slug keeps its case, since Ashby's API needs it as written.
 */
public record JobBoardPostingLink(BoardType boardType, String boardSlug, String postingId) {

    public static Optional<JobBoardPostingLink> parse(String url) {
        if (url == null) {
            return Optional.empty();
        }
        URI uri;
        try {
            uri = new URI(url.strip());
        } catch (URISyntaxException e) {
            return Optional.empty();
        }
        if (uri.getHost() == null || uri.getPath() == null) {
            return Optional.empty();
        }
        String[] segments = uri.getPath().replaceFirst("^/", "").split("/");
        return switch (uri.getHost().toLowerCase(Locale.ROOT)) {
            case "boards.greenhouse.io", "job-boards.greenhouse.io",
                 "boards.eu.greenhouse.io", "job-boards.eu.greenhouse.io" ->
                    segments.length >= 3 && segments[1].equals("jobs")
                            ? link(BoardType.GREENHOUSE, segments[0], segments[2])
                            : Optional.empty();
            case "jobs.lever.co", "jobs.eu.lever.co" ->
                    segments.length >= 2 ? link(BoardType.LEVER, segments[0], segments[1]) : Optional.empty();
            case "jobs.ashbyhq.com" ->
                    segments.length >= 2 ? link(BoardType.ASHBY, segments[0], segments[1]) : Optional.empty();
            default -> Optional.empty();
        };
    }

    private static Optional<JobBoardPostingLink> link(BoardType boardType, String boardSlug, String postingId) {
        if (boardSlug.isBlank() || postingId.isBlank()) {
            return Optional.empty();
        }
        return Optional.of(new JobBoardPostingLink(boardType, boardSlug, postingId));
    }
}
