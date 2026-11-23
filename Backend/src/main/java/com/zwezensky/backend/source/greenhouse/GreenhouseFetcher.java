package com.zwezensky.backend.source.greenhouse;

import com.zwezensky.backend.job.Job;
import com.zwezensky.backend.source.JobSourceFetcher;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;

@Component
public class GreenhouseFetcher implements JobSourceFetcher {

    private final GreenhouseProperties properties;
    private final GreenhouseClient client;
    private final GreenhouseNormalizer normalizer;

    public GreenhouseFetcher(GreenhouseProperties properties,
                             GreenhouseClient client,
                             GreenhouseNormalizer normalizer) {
        this.properties = properties;
        this.client = client;
        this.normalizer = normalizer;
    }

    @Override
    public List<Job> fetchJobs() {
        return properties.boardSlugs().stream()
                .flatMap(boardSlug -> client.fetchJobs(boardSlug).stream()
                        .map(posting -> normalizer.normalize(posting, boardSlug))
                        .flatMap(Optional::stream))
                .toList();
    }
}
