package com.zwezensky.backend.source;

import com.zwezensky.backend.job.Job;

import java.util.List;
import java.util.Objects;

/**
 * @param jobs           the normalized jobs
 * @param quotaRemaining jobs the source's paid plan has left this month, or null if it has no quota or didn't report one
 */
public record FetchResult(List<Job> jobs, Integer quotaRemaining) {

    public static FetchResult withoutQuota(List<Job> jobs) {
        return new FetchResult(jobs, null);
    }

    // Each call reports the quota after its own jobs were counted, so the lowest is the latest.
    public static Integer lowestQuotaRemaining(List<FetchResult> fetchResults) {
        return fetchResults.stream()
                .map(FetchResult::quotaRemaining)
                .filter(Objects::nonNull)
                .min(Integer::compare)
                .orElse(null);
    }
}
