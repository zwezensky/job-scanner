package com.zwezensky.backend.run;

import com.zwezensky.backend.scoring.ScoringSummary;

/**
 * @param fetched     jobs returned by all sources, after normalizing
 * @param matched     postings that passed the filters
 * @param saved       matches stored for the first time
 * @param skipped     matches already stored by an earlier run
 * @param scoring     what Claude scoring did with the digest candidates
 * @param emailSent   whether the digest email went out
 * @param emailedJobs how many jobs that email listed
 * @param hirebaseQuotaRemaining jobs left in this month's Hirebase quota, or null if Hirebase didn't answer
 */
public record RunResult(int fetched,
                        int matched,
                        int saved,
                        int skipped,
                        ScoringSummary scoring,
                        boolean emailSent,
                        int emailedJobs,
                        Integer hirebaseQuotaRemaining) {
}
