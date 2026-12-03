package com.zwezensky.backend.source.ashby;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.util.List;

@Component
public class AshbyClient {

    private static final Logger log = LoggerFactory.getLogger(AshbyClient.class);

    private final RestClient restClient;

    public AshbyClient(RestClient.Builder builder, AshbyProperties properties) {
        this.restClient = builder.baseUrl(properties.baseUrl()).build();
    }

    /**
     * Fetches every open posting on one board, with pay. Never throws: a wrong slug (404),
     * an Ashby outage or a timeout is logged and returns an empty list.
     */
    public List<AshbyJobBoard.Posting> fetchPostings(String boardSlug) {
        try {
            AshbyJobBoard board = restClient.get()
                    .uri("/{slug}?includeCompensation=true", boardSlug)
                    .retrieve()
                    .body(AshbyJobBoard.class);

            if (board == null || board.jobs() == null) {
                return List.of();
            }
            log.info("Ashby board '{}': fetched {} postings", boardSlug, board.jobs().size());
            return board.jobs();
        } catch (RestClientException e) {
            log.warn("Ashby board '{}': fetch failed: {}", boardSlug, e.getMessage());
            return List.of();
        }
    }
}
