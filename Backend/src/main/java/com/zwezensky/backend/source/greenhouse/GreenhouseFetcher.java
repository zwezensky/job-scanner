package com.zwezensky.backend.source.greenhouse;

import com.zwezensky.backend.source.FetchResult;
import com.zwezensky.backend.source.JobSourceFetcher;
import com.zwezensky.backend.watchlist.BoardType;
import com.zwezensky.backend.watchlist.WatchlistCompanyRepository;
import org.springframework.stereotype.Component;

import java.util.Optional;

@Component
public class GreenhouseFetcher implements JobSourceFetcher {

    private final WatchlistCompanyRepository watchlistCompanyRepository;
    private final GreenhouseClient client;
    private final GreenhouseNormalizer normalizer;

    public GreenhouseFetcher(WatchlistCompanyRepository watchlistCompanyRepository,
                             GreenhouseClient client,
                             GreenhouseNormalizer normalizer) {
        this.watchlistCompanyRepository = watchlistCompanyRepository;
        this.client = client;
        this.normalizer = normalizer;
    }

    @Override
    public FetchResult fetchJobs() {
        return FetchResult.withoutQuota(watchlistCompanyRepository.findByBoardTypeOrderByCompanyName(BoardType.GREENHOUSE).stream()
                .flatMap(company -> client.fetchJobs(company.getBoardSlug()).stream()
                        .map(posting -> normalizer.normalize(posting, company.getCompanyName()))
                        .flatMap(Optional::stream))
                .toList());
    }
}
