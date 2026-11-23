package com.zwezensky.backend.source.lever;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.util.List;

@Component
public class LeverClient {

    private static final Logger log = LoggerFactory.getLogger(LeverClient.class);

    private static final ParameterizedTypeReference<List<LeverPosting>> POSTING_LIST = new ParameterizedTypeReference<>() {
    };

    private final RestClient restClient;

    public LeverClient(RestClient.Builder builder, LeverProperties properties) {
        this.restClient = builder.baseUrl(properties.baseUrl()).build();
    }

    /**
     * Fetches every open posting for one company. Never throws: a wrong slug (404),
     * a Lever outage or a timeout is logged and returns an empty list.
     */
    public List<LeverPosting> fetchPostings(String companySlug) {
        try {
            List<LeverPosting> postings = restClient.get()
                    .uri("/{slug}?mode=json", companySlug)
                    .retrieve()
                    .body(POSTING_LIST);

            if (postings == null) {
                return List.of();
            }
            log.info("Lever company '{}': fetched {} postings", companySlug, postings.size());
            return postings;
        } catch (RestClientException e) {
            log.warn("Lever company '{}': fetch failed: {}", companySlug, e.getMessage());
            return List.of();
        }
    }
}
