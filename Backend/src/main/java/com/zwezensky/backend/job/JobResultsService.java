package com.zwezensky.backend.job;

import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.Duration;
import java.util.List;

@Service
public class JobResultsService {

    public static final int DEFAULT_WINDOW_DAYS = 7;
    public static final int MAX_WINDOW_DAYS = 30;

    private final JobRepository jobRepository;
    private final Clock clock;

    public JobResultsService(JobRepository jobRepository, Clock clock) {
        this.jobRepository = jobRepository;
        this.clock = clock;
    }

    public List<JobResultDto> listRecentJobs(int days) {
        return jobRepository.findByCreatedAtGreaterThanEqualOrderByCreatedAtDesc(clock.instant().minus(Duration.ofDays(days)))
                .stream()
                .map(JobResultDto::from)
                .toList();
    }
}
