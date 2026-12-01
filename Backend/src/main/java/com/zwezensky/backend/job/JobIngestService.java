package com.zwezensky.backend.job;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;

import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
public class JobIngestService {

    private static final Logger log = LoggerFactory.getLogger(JobIngestService.class);

    private final JobRepository jobRepository;

    public JobIngestService(JobRepository jobRepository) {
        this.jobRepository = jobRepository;
    }

    /**
     * Saves the jobs not already stored, matching on (source, externalId).
     * Duplicates within the same batch are skipped too.
     *
     * Deliberately not transactional: each save commits on its own, so a job the database
     * rejects can't take the rest of the batch with it.
     */
    public IngestResult ingest(List<Job> jobs) {
        Map<JobSource, Set<String>> knownIdsBySource = new EnumMap<>(JobSource.class);

        List<Job> newJobs = jobs.stream()
                .filter(job -> knownIdsBySource
                        .computeIfAbsent(job.getSource(), source -> new HashSet<>(jobRepository.findExternalIdsBySource(source)))
                        .add(job.getExternalId()))
                .toList();

        int saved = (int) newJobs.stream().filter(this::trySave).count();
        return new IngestResult(saved, jobs.size() - newJobs.size());
    }

    // Only bad data is caught. A database outage still fails the run.
    private boolean trySave(Job job) {
        try {
            jobRepository.save(job);
            return true;
        } catch (DataIntegrityViolationException e) {
            log.error("Job rejected by the database, skipping it: {} {} | {} | {}",
                    job.getSource(), job.getExternalId(), job.getCompany(), job.getTitle(), e);
            return false;
        }
    }
}
