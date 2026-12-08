package com.zwezensky.backend.source.ashby;

import com.zwezensky.backend.source.FetchResult;
import com.zwezensky.backend.source.JobSourceFetcher;
import com.zwezensky.backend.watchlist.BoardType;
import com.zwezensky.backend.watchlist.WatchlistCompanyRepository;
import org.springframework.stereotype.Component;

import java.util.Optional;

@Component
public class AshbyFetcher implements JobSourceFetcher {

    private final WatchlistCompanyRepository watchlistCompanyRepository;
    private final AshbyClient client;
    private final AshbyNormalizer normalizer;

    public AshbyFetcher(WatchlistCompanyRepository watchlistCompanyRepository,
                        AshbyClient client,
                        AshbyNormalizer normalizer) {
        this.watchlistCompanyRepository = watchlistCompanyRepository;
        this.client = client;
        this.normalizer = normalizer;
    }

    @Override
    public FetchResult fetchJobs() {
        return FetchResult.withoutQuota(watchlistCompanyRepository.findByBoardTypeOrderByCompanyName(BoardType.ASHBY).stream()
                .flatMap(company -> client.fetchPostings(company.getBoardSlug()).stream()
                        .map(posting -> normalizer.normalize(posting, company.getCompanyName()))
                        .flatMap(Optional::stream))
                .toList());
    }
}
