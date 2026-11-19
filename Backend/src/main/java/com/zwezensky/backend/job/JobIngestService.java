package com.zwezensky.backend.job;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Service
public class JobIngestService {

    private final JobRepository jobRepository;

    public JobIngestService(JobRepository jobRepository) {
        this.jobRepository = jobRepository;
    }

    /**
     * Saves the jobs not already stored for this source, matching on externalId.
     * Duplicates within the same batch are skipped too.
     */
    @Transactional
    public IngestResult ingest(JobSource source, List<Job> jobs) {
        Set<String> knownIds = new HashSet<>(jobRepository.findExternalIdsBySource(source));

        List<Job> newJobs = jobs.stream()
                .filter(job -> knownIds.add(job.getExternalId()))
                .toList();

        jobRepository.saveAll(newJobs);
        return new IngestResult(newJobs.size(), jobs.size() - newJobs.size());
    }
}
