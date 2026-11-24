package com.zwezensky.backend.filter;

import com.zwezensky.backend.job.Job;
import com.zwezensky.backend.settings.FilterSettings;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Instant;

@Component
@Order(1)
public class RecencyFilter implements JobFilter {

    private final Clock clock;

    public RecencyFilter(Clock clock) {
        this.clock = clock;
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
    public boolean accepts(Job job, FilterSettings settings) {
        Instant postedAt = job.getPostedAt();
        return postedAt == null || !postedAt.isBefore(clock.instant().minus(settings.maxAge()));
    }
}
