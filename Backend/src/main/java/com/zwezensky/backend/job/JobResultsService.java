package com.zwezensky.backend.job;

import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.Duration;
import java.util.List;

@Service
public class JobResultsService {

    private static final Duration RESULTS_WINDOW = Duration.ofDays(30);

    private final JobRepository jobRepository;
    private final Clock clock;

    public JobResultsService(JobRepository jobRepository, Clock clock) {
        this.jobRepository = jobRepository;
        this.clock = clock;
    }

    public List<JobResultDto> listRecentJobs() {
        return jobRepository.findByCreatedAtGreaterThanEqualOrderByCreatedAtDesc(clock.instant().minus(RESULTS_WINDOW))
                .stream()
                .map(JobResultDto::from)
                .toList();
    }
}
