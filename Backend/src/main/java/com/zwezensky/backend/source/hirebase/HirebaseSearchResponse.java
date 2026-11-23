package com.zwezensky.backend.source.hirebase;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public record HirebaseSearchResponse(List<Posting> jobs, @JsonProperty("total_count") int totalCount) {

    /**
     * @param id              Hirebase's id for the posting; becomes Job.externalId
     * @param locationType    "Remote", "Hybrid", or "In-Person"
     * @param locations       structured places; location_raw is skipped because it's messy ("Brentwood, Tennessee, ")
     * @param datePosted      the board's posted date, which can reset when a job is reposted
     * @param firstIngested   when Hirebase first saw the job, in UTC without a zone; drives the cursor
     * @param description     HTML, shortened by Hirebase
     * @param descriptionRaw  the full original HTML, returned because the request asks for it
     */
    public record Posting(
            @JsonProperty("_id") String id,
            @JsonProperty("job_title") String jobTitle,
            @JsonProperty("company_name") String companyName,
            @JsonProperty("application_link") String applicationLink,
            @JsonProperty("location_type") String locationType,
            List<HirebaseGeoLocation> locations,
            @JsonProperty("salary_range") SalaryRange salaryRange,
            @JsonProperty("date_posted") LocalDate datePosted,
            @JsonProperty("first_ingested") LocalDateTime firstIngested,
            String description,
            @JsonProperty("description_raw") String descriptionRaw) {
    }

    /** @param period "yearly", "year", "monthly", "daily", "hourly", or "hour" */
    public record SalaryRange(Double min, Double max, String currency, String period) {
    }
}
