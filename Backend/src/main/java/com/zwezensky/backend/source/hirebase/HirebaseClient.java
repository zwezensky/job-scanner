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
     * @param quotaRemaining jobs left in this month's quota, or null if the search failed or the header was missing
     */
    public record SearchResult(List<HirebaseSearchResponse.Posting> postings, Integer quotaRemaining) {
    }

    /**
     * Runs one search. Never throws: an outage, a bad request (422), or the monthly
     * cap (429) is logged and returns no postings, so the caller's cursor stays put.
     */
    public SearchResult search(String searchName, HirebaseSearchRequest request) {
        try {
            ResponseEntity<HirebaseSearchResponse> response = restClient.post()
                    .uri("/jobs/search")
                    .body(request)
                    .retrieve()
                    .toEntity(HirebaseSearchResponse.class);

            HirebaseSearchResponse body = response.getBody();
            List<HirebaseSearchResponse.Posting> postings = body == null || body.jobs() == null ? List.of() : body.jobs();
            Integer quotaRemaining = parseQuota(response.getHeaders().getFirst(REMAINING_QUOTA_HEADER));
            log.info("Hirebase search '{}': fetched {} of {} new postings; monthly quota left: {}",
                    searchName, postings.size(), body == null ? 0 : body.totalCount(), quotaRemaining);
            return new SearchResult(postings, quotaRemaining);
        } catch (RestClientException e) {
            log.warn("Hirebase search '{}': fetch failed: {}", searchName, e.getMessage());
            return new SearchResult(List.of(), null);
        }
    }

    private static Integer parseQuota(String headerValue) {
        if (headerValue == null) {
            return null;
        }
        try {
            return Integer.valueOf(headerValue.trim());
        } catch (NumberFormatException e) {
            log.warn("Hirebase: unreadable {} header: {}", REMAINING_QUOTA_HEADER, headerValue);
            return null;
        }
    }
}
