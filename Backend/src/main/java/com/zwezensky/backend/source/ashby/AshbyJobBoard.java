package com.zwezensky.backend.source.ashby;

import com.zwezensky.backend.source.PayRange;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

/** GET /posting-api/job-board/{slug}?includeCompensation=true, reduced to the fields we use. */
public record AshbyJobBoard(List<Posting> jobs) {

    /**
     * @param id                 Ashby's UUID for the posting, the same one that's in its jobs.ashbyhq.com URL
     * @param location           the primary location's name, such as "New York, NY (HQ)" or "Remote (US)"
     * @param secondaryLocations other places the job can be done from
     * @param workplaceType      "Remote", "Hybrid", "OnSite", or null
     * @param isListed           false for postings hidden from the public board
     * @param compensation       null when the company hides pay
     */
    public record Posting(String id,
                          String title,
                          String location,
                          List<SecondaryLocation> secondaryLocations,
                          Address address,
                          String workplaceType,
                          Boolean isListed,
                          OffsetDateTime publishedAt,
                          String jobUrl,
                          String descriptionPlain,
                          Compensation compensation) {

        public Optional<PayRange> annualUsdSalary() {
            if (compensation == null || compensation.summaryComponents() == null) {
                return Optional.empty();
            }
            return compensation.summaryComponents().stream()
                    .filter(component -> "Salary".equals(component.compensationType())
                            && "USD".equals(component.currencyCode())
                            && "1 YEAR".equals(component.interval())
                            && component.minValue() != null
                            && component.maxValue() != null)
                    .findFirst()
                    .map(salary -> new PayRange((int) Math.round(salary.minValue()), (int) Math.round(salary.maxValue())));
        }
    }

    public record SecondaryLocation(String location) {
    }

    public record Address(PostalAddress postalAddress) {
    }

    /** @param addressCountry free text, such as "USA" or "United States" */
    public record PostalAddress(String addressCountry) {
    }

    /** @param summaryComponents one entry per pay type, with several tiers already combined into one range */
    public record Compensation(List<SummaryComponent> summaryComponents) {
    }

    /**
     * @param compensationType such as "Salary" or "EquityPercentage"
     * @param interval         such as "1 YEAR" or "1 HOUR"
     */
    public record SummaryComponent(String compensationType,
                                   String interval,
                                   String currencyCode,
                                   Double minValue,
                                   Double maxValue) {
    }
}
