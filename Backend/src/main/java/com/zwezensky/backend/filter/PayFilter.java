package com.zwezensky.backend.filter;

import com.zwezensky.backend.job.Job;
import com.zwezensky.backend.settings.FilterSettings;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

@Component
@Order(4)
public class PayFilter implements JobFilter {

    @Override
    public String name() {
        return "pay";
    }

    /** Only the top of the range counts. With no top posted, the job might still pay enough, so it passes. */
    @Override
    public boolean accepts(Job job, FilterSettings settings) {
        Integer payMax = job.getPayMax();
        return payMax == null || payMax >= settings.payFloor();
    }
}
