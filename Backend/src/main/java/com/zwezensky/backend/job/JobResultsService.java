package com.zwezensky.backend.job;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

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
        return toDtos(jobRepository.findByCreatedAtGreaterThanEqualOrderByCreatedAtDesc(windowStart(days)));
    }

    public List<JobResultDto> listSavedJobs() {
        return toDtos(jobRepository.findBySavedTrueOrderByCreatedAtDesc());
    }

    public List<JobResultDto> listUnseenJobs() {
        return toDtos(jobRepository.findBySeenFalseAndCreatedAtGreaterThanEqualOrderByCreatedAtDesc(windowStart(MAX_WINDOW_DAYS)));
    }

    public Optional<String> loadDescription(long jobId) {
        return Optional.ofNullable(findJob(jobId).getDescription());
    }

    @Transactional
    public void markSeen(List<Long> jobIds) {
        jobRepository.markSeen(jobIds);
    }

    @Transactional
    public void setSaved(long jobId, boolean saved) {
        findJob(jobId).setSaved(saved);
    }

    @Transactional
    public void setNotes(long jobId, String notes) {
        findJob(jobId).setNotes(notes == null || notes.isBlank() ? null : notes.strip());
    }

    @Transactional
    public JobResultDto setApplicationStatus(long jobId, ApplicationStatus applicationStatus) {
        Job job = findJob(jobId);
        job.setApplicationStatus(applicationStatus, clock.instant());
        return JobResultDto.from(job);
    }

    private Instant windowStart(int days) {
        return clock.instant().minus(Duration.ofDays(days));
    }

    private Job findJob(long jobId) {
        return jobRepository.findById(jobId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "No job with id " + jobId));
    }

    private static List<JobResultDto> toDtos(List<Job> jobs) {
        return jobs.stream().map(JobResultDto::from).toList();
    }
}
