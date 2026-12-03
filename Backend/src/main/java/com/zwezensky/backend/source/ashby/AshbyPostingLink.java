package com.zwezensky.backend.source.ashby;

import java.net.URI;
import java.net.URISyntaxException;
import java.util.Optional;

public record AshbyPostingLink(String boardSlug, String postingId) {

    private static final String ASHBY_JOBS_HOST = "jobs.ashbyhq.com";

    public static Optional<AshbyPostingLink> parse(String url) {
        if (url == null) {
            return Optional.empty();
        }
        URI uri;
        try {
            uri = new URI(url.strip());
        } catch (URISyntaxException e) {
            return Optional.empty();
        }
        if (ASHBY_JOBS_HOST.equalsIgnoreCase(uri.getHost()) == false || uri.getPath() == null) {
            return Optional.empty();
        }
        String[] segments = uri.getPath().replaceFirst("^/", "").split("/");
        if (segments.length < 2 || segments[0].isBlank() || segments[1].isBlank()) {
            return Optional.empty();
        }
        return Optional.of(new AshbyPostingLink(segments[0], segments[1]));
    }
}
