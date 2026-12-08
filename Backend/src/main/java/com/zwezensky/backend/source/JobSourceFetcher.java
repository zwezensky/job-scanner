package com.zwezensky.backend.source;

/**
 * One job board. Spring injects every implementation into RunService, so a new
 * source is picked up just by adding a bean.
 */
public interface JobSourceFetcher {

    /**
     * Fetches and normalizes the postings from every configured board for this source.
     * A board that can't be reached is logged and skipped, so one bad board can't
     * hide the others.
     */
    FetchResult fetchJobs();
}
