package com.zwezensky.backend.source.hirebase;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;

/**
 * The body of POST /jobs/search. Hirebase rejects unknown fields with a 422, so only
 * documented names belong here. Sorting oldest first means jobs past the limit
 * wait for the next run instead of being skipped.
 *
 * @param jobTitles     OR'd title words; a "-" prefix excludes a word
 * @param ingestedAfter inclusive, so callers pass a time just past the last job already read
 * @param daysAgo       skips jobs posted before this many days ago, which Hirebase may ingest late
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record HirebaseSearchRequest(
        @JsonProperty("job_titles") List<String> jobTitles,
        @JsonProperty("technology_slugs") List<String> technologySlugs,
        @JsonProperty("location_types") List<String> locationTypes,
        @JsonProperty("geo_locations") List<HirebaseGeoLocation> geoLocations,
        Salary salary,
        @JsonProperty("include_no_salary") String includeNoSalary,
        @JsonProperty("hide_recruiting_agencies") boolean hideRecruitingAgencies,
        @JsonProperty("ingested_after") String ingestedAfter,
        @JsonProperty("days_ago") int daysAgo,
        @JsonProperty("sort_by") String sortBy,
        @JsonProperty("sort_order") String sortOrder,
        @JsonProperty("return_raw_description") String returnRawDescription,
        int limit) {

    public record Salary(int min) {
    }
}
