package com.zwezensky.backend.filter;

import com.zwezensky.backend.job.Job;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

@Component
@Order(4)
public class PayFilter implements JobFilter {

    private final int payFloor;

    public PayFilter(FilterProperties properties) {
        this.payFloor = properties.payFloor();
    }

    @Override
    public String name() {
        return "pay";
    }

    /** Only the top of the range counts. With no top posted, the job might still pay enough, so it passes. */
    @Override
    public boolean accepts(Job job) {
        Integer payMax = job.getPayMax();
        return payMax == null || payMax >= payFloor;
    }
}
