package com.zwezensky.backend.source.hirebase;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.util.List;

@Component
public class HirebaseClient {

    private static final Logger log = LoggerFactory.getLogger(HirebaseClient.class);

    private static final String REMAINING_QUOTA_HEADER = "Hirebase-Usage-Included-Remaining";

    private final RestClient restClient;

    public HirebaseClient(RestClient.Builder builder, HirebaseProperties properties) {
        this.restClient = builder
                .baseUrl(properties.baseUrl())
                .defaultHeader("x-api-key", properties.apiKey())
                .build();
    }

    /**
     * Runs one search. Never throws: an outage, a bad request (422), or the monthly
     * cap (429) is logged and returns an empty list, so the caller's cursor stays put.
     */
    public List<HirebaseSearchResponse.Posting> search(String searchName, HirebaseSearchRequest request) {
        try {
            ResponseEntity<HirebaseSearchResponse> response = restClient.post()
                    .uri("/jobs/search")
                    .body(request)
                    .retrieve()
                    .toEntity(HirebaseSearchResponse.class);

            HirebaseSearchResponse body = response.getBody();
            List<HirebaseSearchResponse.Posting> postings = body == null || body.jobs() == null ? List.of() : body.jobs();
            log.info("Hirebase search '{}': fetched {} of {} new postings; monthly quota left: {}",
                    searchName, postings.size(), body == null ? 0 : body.totalCount(),
                    response.getHeaders().getFirst(REMAINING_QUOTA_HEADER));
            return postings;
        } catch (RestClientException e) {
            log.warn("Hirebase search '{}': fetch failed: {}", searchName, e.getMessage());
            return List.of();
        }
    }
}
