package com.zwezensky.backend.filter;

import com.zwezensky.backend.job.Job;
import com.zwezensky.backend.settings.FilterSettings;

public interface JobFilter {

    String name();

    boolean accepts(Job job, FilterSettings settings);
}
