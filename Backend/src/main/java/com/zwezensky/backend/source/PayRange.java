package com.zwezensky.backend.source;

/** An annual US dollar pay range read from a posting. */
public record PayRange(int min, int max) {

    /** The smallest range covering both, for postings that list several pay zones. */
    public PayRange widenedBy(PayRange other) {
        return new PayRange(Math.min(min, other.min), Math.max(max, other.max));
    }
}
