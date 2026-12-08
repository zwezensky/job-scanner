package com.zwezensky.backend.source.hirebase;

import com.zwezensky.backend.job.Job;
import com.zwezensky.backend.settings.FilterSettings;
import com.zwezensky.backend.settings.SettingsService;
import com.zwezensky.backend.source.FetchResult;
import com.zwezensky.backend.source.JobBoardPostingLink;
import com.zwezensky.backend.source.JobSourceFetcher;
import com.zwezensky.backend.source.SourceCursor;
import com.zwezensky.backend.source.SourceCursorRepository;
import com.zwezensky.backend.source.ashby.AshbyPayService;
import com.zwezensky.backend.watchlist.BoardType;
import com.zwezensky.backend.watchlist.WatchlistCompanyRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Hirebase charges per job returned, so each search keeps a cursor and asks only for jobs
 * it hasn't seen. The search reuses the title and pay filter settings, so quota isn't spent
 * on jobs those filters would reject; the filters still run afterward as the final check.
 * Jobs linked to a board on the watchlist are dropped, since that board's own fetcher already gets them.
 * Hirebase often misses pay on the other jobs hosted on Ashby, so Ashby fills it in before the filters run.
 */
@Component
public class HirebaseFetcher implements JobSourceFetcher {

    private static final Logger log = LoggerFactory.getLogger(HirebaseFetcher.class);

    private final HirebaseProperties properties;
    private final SettingsService settingsService;
    private final HirebaseClient client;
    private final HirebaseNormalizer normalizer;
    private final AshbyPayService ashbyPayService;
    private final WatchlistCompanyRepository watchlistCompanyRepository;
    private final SourceCursorRepository cursorRepository;
    private final Clock clock;

    public HirebaseFetcher(HirebaseProperties properties,
                           SettingsService settingsService,
                           HirebaseClient client,
                           HirebaseNormalizer normalizer,
                           AshbyPayService ashbyPayService,
                           WatchlistCompanyRepository watchlistCompanyRepository,
                           SourceCursorRepository cursorRepository,
                           Clock clock) {
        this.properties = properties;
        this.settingsService = settingsService;
        this.client = client;
        this.normalizer = normalizer;
        this.ashbyPayService = ashbyPayService;
        this.watchlistCompanyRepository = watchlistCompanyRepository;
        this.cursorRepository = cursorRepository;
        this.clock = clock;
    }

    @Override
    public FetchResult fetchJobs() {
        if (properties.apiKey() == null || properties.apiKey().isBlank()) {
            log.info("HIREBASE_API_KEY isn't set, so the Hirebase searches are skipped");
            return FetchResult.withoutQuota(List.of());
        }
        FilterSettings filterSettings = settingsService.loadFilterSettings();
        List<FetchResult> searchResults = properties.searches().stream()
                .map(search -> runSearch(search, filterSettings))
                .toList();
        List<Job> jobs = dropJobsFromWatchedBoards(searchResults.stream()
                .flatMap(result -> result.jobs().stream())
                .toList());
        ashbyPayService.fillMissingPay(jobs);
        return new FetchResult(jobs, FetchResult.lowestQuotaRemaining(searchResults));
    }

    private record WatchedBoard(BoardType boardType, String boardSlug) {
    }

    private List<Job> dropJobsFromWatchedBoards(List<Job> jobs) {
        Set<WatchedBoard> watchedBoards = watchlistCompanyRepository.findAllByOrderByCompanyName().stream()
                .map(company -> new WatchedBoard(company.getBoardType(), company.getBoardSlug()))
                .collect(Collectors.toSet());
        Map<BoardType, Long> droppedCountsByBoardType = new EnumMap<>(BoardType.class);
        List<Job> unwatchedJobs = new ArrayList<>();
        for (Job job : jobs) {
            Optional<BoardType> watchedBoardType = watchedBoardTypeOf(job, watchedBoards);
            if (watchedBoardType.isPresent()) {
                droppedCountsByBoardType.merge(watchedBoardType.get(), 1L, Long::sum);
            } else {
                unwatchedJobs.add(job);
            }
        }
        if (droppedCountsByBoardType.isEmpty() == false) {
            log.info("Hirebase: dropped jobs from boards on the watchlist: {}", droppedCountsByBoardType);
        }
        return unwatchedJobs;
    }

    // Watchlist slugs are stored lowercase, but Hirebase links keep the board's own case (jobs.lever.co/Flex).
    private static Optional<BoardType> watchedBoardTypeOf(Job job, Set<WatchedBoard> watchedBoards) {
        return JobBoardPostingLink.parse(job.getUrl())
                .filter(link -> watchedBoards.contains(
                        new WatchedBoard(link.boardType(), link.boardSlug().toLowerCase(Locale.ROOT))))
                .map(JobBoardPostingLink::boardType);
    }

    /**
     * The cursor moves as soon as the jobs are fetched, before they're stored, so a failing
     * run can't buy the same jobs again on every retry. Jobs are lost only if the app or
     * database goes down in between, since ingest saves each job separately.
     */
    private FetchResult runSearch(HirebaseProperties.Search search, FilterSettings filterSettings) {
        String cursorName = "hirebase." + search.name();
        // A new search starts as far back as the recency filter reaches.
        SourceCursor cursor = cursorRepository.findById(cursorName)
                .orElseGet(() -> new SourceCursor(cursorName, clock.instant().minus(filterSettings.maxAge())));

        HirebaseClient.SearchResult searchResult = client.search(
                search.name(), requestFor(search, filterSettings, cursor.getLastSeenAt()));

        searchResult.postings().stream()
                .map(HirebaseSearchResponse.Posting::firstIngested)
                .filter(Objects::nonNull)
                .max(Comparable::compareTo)
                .ifPresent(newest -> {
                    cursor.advanceTo(newest.toInstant(ZoneOffset.UTC));
                    cursorRepository.save(cursor);
                });

        List<Job> jobs = searchResult.postings().stream()
                .map(normalizer::normalize)
                .flatMap(Optional::stream)
                .toList();
        return new FetchResult(jobs, searchResult.quotaRemaining());
    }

    private HirebaseSearchRequest requestFor(HirebaseProperties.Search search,
                                             FilterSettings filterSettings,
                                             Instant lastSeenAt) {
        return new HirebaseSearchRequest(
                jobTitles(filterSettings),
                properties.technologySlugs(),
                search.locationTypes(),
                search.geoLocations(),
                new HirebaseSearchRequest.Salary(filterSettings.payFloor()),
                "true",
                true,
                lastSeenAt.plusMillis(1).toString(),
                daysAgo(filterSettings.maxAge()),
                "first_ingested",
                "asc",
                "true",
                search.limit());
    }

    static int daysAgo(Duration maxAge) {
        return (int) Math.ceil(maxAge.toMinutes() / (double) Duration.ofDays(1).toMinutes());
    }

    // Hirebase excludes a title word written with a leading "-".
    private static List<String> jobTitles(FilterSettings filterSettings) {
        return Stream.concat(
                        filterSettings.titleKeywords().stream(),
                        filterSettings.excludedTitleWords().stream().map(word -> "-" + word))
                .toList();
    }
}
