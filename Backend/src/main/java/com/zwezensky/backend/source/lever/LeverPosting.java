package com.zwezensky.backend.source.lever;

import java.util.List;

/**
 * One posting from GET /postings/{slug}?mode=json, which returns a JSON array of these.
 * Reduced to the fields we use; Jackson ignores the rest.
 *
 * @param id               Lever's UUID for the posting; becomes Job.externalId
 * @param text             the job title
 * @param workplaceType    "remote", "hybrid", "onsite", or "unspecified"
 * @param country          two-letter country code, such as "US"; may be null
 * @param createdAt        when the posting was created, in epoch milliseconds
 * @param descriptionPlain only the opening section of the description
 * @param lists            the titled sections, such as "What you'll need", as HTML
 * @param additionalPlain  the closing section, where pay is usually written out
 * @param salaryRange      structured pay; rarely filled in
 */
public record LeverPosting(
        String id,
        String text,
        Categories categories,
        String workplaceType,
        String country,
        Long createdAt,
        String hostedUrl,
        String descriptionPlain,
        List<Section> lists,
        String additionalPlain,
        SalaryRange salaryRange) {

    public record Categories(String location) {
    }

    /** @param content the section's bullet list, as HTML */
    public record Section(String text, String content) {
    }

    /** @param interval such as "per-year-salary" or "per-hour-wage" */
    public record SalaryRange(Integer min, Integer max, String currency, String interval) {
    }
}
