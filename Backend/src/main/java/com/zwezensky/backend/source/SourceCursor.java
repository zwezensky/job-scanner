package com.zwezensky.backend.source;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;

/**
 * How far a polling source has read, so the next run asks only for newer jobs.
 * Used by sources that charge per job returned, where re-fetching costs quota.
 */
@Entity
@Table(name = "source_cursor")
public class SourceCursor {

    @Id
    @Column(length = 64)
    private String name;

    @Column(name = "last_seen_at", nullable = false)
    private Instant lastSeenAt;

    protected SourceCursor() {
    }

    public SourceCursor(String name, Instant lastSeenAt) {
        this.name = name;
        this.lastSeenAt = lastSeenAt;
    }

    public Instant getLastSeenAt() {
        return lastSeenAt;
    }

    /** Never moves backward. */
    public void advanceTo(Instant seenAt) {
        if (seenAt.isAfter(lastSeenAt)) {
            lastSeenAt = seenAt;
        }
    }
}
