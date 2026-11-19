package com.zwezensky.backend.source.greenhouse;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.time.OffsetDateTime;
import java.util.List;

/**
 * The JSON returned by GET /boards/{slug}/jobs?content=true, reduced to the
 * fields we use. Jackson ignores every other field in the response.
 */
public record GreenhouseResponse(List<Posting> jobs) {

    /**
     * One posting as Greenhouse sends it, before normalization.
     *
     * @param id             Greenhouse's id for the posting; becomes Job.externalId
     * @param title          job title as written by the company
     * @param companyName    display name of the company
     * @param location       free-text location; may be null
     * @param absoluteUrl    public link to the posting
     * @param firstPublished when the posting first went live. Used instead of
     *                       updated_at, which changes on every edit
     * @param content        description as HTML with the tags escaped
     *                       (&amp;lt;h2&amp;gt;...); may be null
     */
    public record Posting(
            long id,
            String title,
            @JsonProperty("company_name") String companyName,
            Location location,
            @JsonProperty("absolute_url") String absoluteUrl,
            @JsonProperty("first_published") OffsetDateTime firstPublished,
            String content) {
    }

    /** Greenhouse wraps the location in an object: {"name": "Remote - US"}. */
    public record Location(String name) {
    }
}
