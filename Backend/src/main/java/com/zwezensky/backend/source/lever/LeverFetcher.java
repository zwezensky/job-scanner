package com.zwezensky.backend.source.lever;

import com.zwezensky.backend.source.FetchResult;
import com.zwezensky.backend.source.JobSourceFetcher;
import com.zwezensky.backend.watchlist.BoardType;
import com.zwezensky.backend.watchlist.WatchlistCompanyRepository;
import org.springframework.stereotype.Component;

import java.util.Optional;

@Component
public class LeverFetcher implements JobSourceFetcher {

    private final WatchlistCompanyRepository watchlistCompanyRepository;
    private final LeverClient client;
    private final LeverNormalizer normalizer;

    public LeverFetcher(WatchlistCompanyRepository watchlistCompanyRepository,
                        LeverClient client,
                        LeverNormalizer normalizer) {
        this.watchlistCompanyRepository = watchlistCompanyRepository;
        this.client = client;
        this.normalizer = normalizer;
    }

    @Override
    public FetchResult fetchJobs() {
        return FetchResult.withoutQuota(watchlistCompanyRepository.findByBoardTypeOrderByCompanyName(BoardType.LEVER).stream()
                .flatMap(company -> client.fetchPostings(company.getBoardSlug()).stream()
                        .map(posting -> normalizer.normalize(posting, company.getCompanyName()))
                        .flatMap(Optional::stream))
                .toList());
    }
}
