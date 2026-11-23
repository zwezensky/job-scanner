package com.zwezensky.backend.source.lever;

import com.zwezensky.backend.job.Job;
import com.zwezensky.backend.source.JobSourceFetcher;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;

@Component
public class LeverFetcher implements JobSourceFetcher {

    private final LeverProperties properties;
    private final LeverClient client;
    private final LeverNormalizer normalizer;

    public LeverFetcher(LeverProperties properties, LeverClient client, LeverNormalizer normalizer) {
        this.properties = properties;
        this.client = client;
        this.normalizer = normalizer;
    }

    @Override
    public List<Job> fetchJobs() {
        return properties.companySlugs().stream()
                .flatMap(companySlug -> client.fetchPostings(companySlug).stream()
                        .map(posting -> normalizer.normalize(posting, companySlug))
                        .flatMap(Optional::stream))
                .toList();
    }
}
