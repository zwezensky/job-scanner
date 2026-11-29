package com.zwezensky.backend.digest;

/** Candidates the digest held back because they have no score yet. */
public record UnscoredJobCounts(long waitingToBeScored, long needsReview) {

    public boolean isEmpty() {
        return waitingToBeScored == 0 && needsReview == 0;
    }
}
