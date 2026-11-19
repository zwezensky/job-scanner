package com.zwezensky.backend.filter;

import com.zwezensky.backend.job.Job;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;

@Component
@Order(1)
public class RecencyFilter implements JobFilter {

    private final Clock clock;
    private final Duration maxAge;

    public RecencyFilter(Clock clock, FilterProperties properties) {
        this.clock = clock;
        this.maxAge = properties.maxAge();
    }

    @Override
    public String name() {
        return "recency";
    }

    /**
     * Filters run before saving, so a job without a posted date counts as first seen now.
     * It passes once, gets stored, and dedupe keeps it from coming back.
     */
    @Override
    public boolean accepts(Job job) {
        Instant postedAt = job.getPostedAt();
        return postedAt == null || !postedAt.isBefore(clock.instant().minus(maxAge));
    }
}
