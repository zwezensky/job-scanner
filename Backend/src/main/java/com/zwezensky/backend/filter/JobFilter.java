package com.zwezensky.backend.filter;

import com.zwezensky.backend.job.Job;

public interface JobFilter {

    String name();

    boolean accepts(Job job);
}
