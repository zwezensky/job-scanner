package com.zwezensky.backend.source.greenhouse;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.util.List;

@Component
public class GreenhouseClient {

    private static final Logger log = LoggerFactory.getLogger(GreenhouseClient.class);

    private final RestClient restClient;

    /**
     * The injected builder is Spring Boot's autoconfigured one, so it already
     * has the app's JSON mapper and the spring.http.clients timeouts.
     */
    public GreenhouseClient(RestClient.Builder builder, GreenhouseProperties properties) {
        this.restClient = builder.baseUrl(properties.baseUrl()).build();
    }

    /**
     * Fetches every open posting on one company's board, with descriptions.
     * Never throws: a wrong slug (404), a Greenhouse outage or a timeout is
     * logged and returns an empty list, so one bad board can't fail a whole run.
     */
    public List<GreenhouseResponse.Posting> fetchJobs(String boardSlug) {
        try {
            GreenhouseResponse response = restClient.get()
                    .uri("/{slug}/jobs?content=true", boardSlug)
                    .retrieve()
                    .body(GreenhouseResponse.class);

            if (response == null || response.jobs() == null) {
                return List.of();
            }
            log.info("Greenhouse board '{}': fetched {} postings", boardSlug, response.jobs().size());
            return response.jobs();
        } catch (RestClientException e) {
            log.warn("Greenhouse board '{}': fetch failed: {}", boardSlug, e.getMessage());
            return List.of();
        }
    }
}
