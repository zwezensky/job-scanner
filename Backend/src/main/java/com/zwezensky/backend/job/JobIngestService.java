package com.zwezensky.backend.job;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
public class JobIngestService {

    private final JobRepository jobRepository;

    public JobIngestService(JobRepository jobRepository) {
        this.jobRepository = jobRepository;
    }

    /**
     * Saves the jobs not already stored, matching on (source, externalId).
     * Duplicates within the same batch are skipped too.
     */
    @Transactional
    public IngestResult ingest(List<Job> jobs) {
        Map<JobSource, Set<String>> knownIdsBySource = new EnumMap<>(JobSource.class);

        List<Job> newJobs = jobs.stream()
                .filter(job -> knownIdsBySource
                        .computeIfAbsent(job.getSource(), source -> new HashSet<>(jobRepository.findExternalIdsBySource(source)))
                        .add(job.getExternalId()))
                .toList();

        jobRepository.saveAll(newJobs);
        return new IngestResult(newJobs.size(), jobs.size() - newJobs.size());
    }
}
