package com.zwezensky.backend.filter;

import com.zwezensky.backend.job.Job;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class JobFilterService {

    private static final Logger log = LoggerFactory.getLogger(JobFilterService.class);

    private final List<JobFilter> filters;

    public JobFilterService(List<JobFilter> filters) {
        this.filters = filters;
    }

    /** A job is counted against the first filter that rejects it, in @Order order. */
    public List<Job> apply(List<Job> jobs) {
        List<Job> matched = new ArrayList<>();
        Map<String, Integer> rejectedBy = new LinkedHashMap<>();
        filters.forEach(filter -> rejectedBy.put(filter.name(), 0));

        for (Job job : jobs) {
            filters.stream()
                    .filter(filter -> !filter.accepts(job))
                    .findFirst()
                    .ifPresentOrElse(
                            filter -> rejectedBy.merge(filter.name(), 1, Integer::sum),
                            () -> matched.add(job));
        }

        log.info("Filters: {} of {} jobs matched, rejected by {}", matched.size(), jobs.size(), rejectedBy);
        return matched;
    }
}
