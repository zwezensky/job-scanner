package com.zwezensky.backend.source.ashby;

import java.util.List;

public record AshbyJobBoard(List<Posting> jobs) {

    /**
     * @param id           Ashby's UUID for the posting, the same one that's in its jobs.ashbyhq.com URL
     * @param compensation null when the company hides pay
     */
    public record Posting(String id, Compensation compensation) {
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
