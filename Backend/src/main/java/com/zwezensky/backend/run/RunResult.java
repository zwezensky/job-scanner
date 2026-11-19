package com.zwezensky.backend.run;

/**
 * @param fetched     postings returned by the boards
 * @param matched     postings that passed the filters
 * @param saved       matches stored for the first time
 * @param skipped     matches already stored by an earlier run
 * @param emailSent   whether the digest email went out
 * @param emailedJobs how many jobs that email listed
 */
public record RunResult(int fetched, int matched, int saved, int skipped, boolean emailSent, int emailedJobs) {
}
