package com.zwezensky.backend.source.hirebase;

import com.zwezensky.backend.job.Job;
import com.zwezensky.backend.settings.FilterSettings;
import com.zwezensky.backend.settings.SettingsService;
import com.zwezensky.backend.source.JobSourceFetcher;
import com.zwezensky.backend.source.SourceCursor;
import com.zwezensky.backend.source.SourceCursorRepository;
import com.zwezensky.backend.source.ashby.AshbyPayService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Stream;

/**
 * Hirebase charges per job returned, so each search keeps a cursor and asks only for jobs
 * it hasn't seen. The search reuses the title and pay filter settings, so quota isn't spent
 * on jobs those filters would reject; the filters still run afterward as the final check.
 * Hirebase often misses pay on jobs hosted on Ashby, so Ashby fills it in before the filters run.
 */
@Component
public class HirebaseFetcher implements JobSourceFetcher {

    private static final Logger log = LoggerFactory.getLogger(HirebaseFetcher.class);

    private final HirebaseProperties properties;
    private final SettingsService settingsService;
    private final HirebaseClient client;
    private final HirebaseNormalizer normalizer;
    private final AshbyPayService ashbyPayService;
    private final SourceCursorRepository cursorRepository;
    private final Clock clock;

    public HirebaseFetcher(HirebaseProperties properties,
                           SettingsService settingsService,
                           HirebaseClient client,
                           HirebaseNormalizer normalizer,
                           AshbyPayService ashbyPayService,
                           SourceCursorRepository cursorRepository,
                           Clock clock) {
        this.properties = properties;
        this.settingsService = settingsService;
        this.client = client;
        this.normalizer = normalizer;
        this.ashbyPayService = ashbyPayService;
        this.cursorRepository = cursorRepository;
        this.clock = clock;
    }

    @Override
    public List<Job> fetchJobs() {
        if (properties.apiKey() == null || properties.apiKey().isBlank()) {
            log.info("HIREBASE_API_KEY isn't set, so the Hirebase searches are skipped");
            return List.of();
        }
        FilterSettings filterSettings = settingsService.loadFilterSettings();
        List<Job> jobs = properties.searches().stream()
                .flatMap(search -> runSearch(search, filterSettings).stream())
                .toList();
        ashbyPayService.fillMissingPay(jobs);
        return jobs;
    }

    /**
     * The cursor moves as soon as the jobs are fetched, before they're stored, so a failing
     * run can't buy the same jobs again on every retry. Jobs are lost only if the app or
     * database goes down in between, since ingest saves each job separately.
     */
    private List<Job> runSearch(HirebaseProperties.Search search, FilterSettings filterSettings) {
        String cursorName = "hirebase." + search.name();
        // A new search starts as far back as the recency filter reaches.
        SourceCursor cursor = cursorRepository.findById(cursorName)
                .orElseGet(() -> new SourceCursor(cursorName, clock.instant().minus(filterSettings.maxAge())));

        List<HirebaseSearchResponse.Posting> postings = client.search(
                search.name(), requestFor(search, filterSettings, cursor.getLastSeenAt()));

        postings.stream()
                .map(HirebaseSearchResponse.Posting::firstIngested)
                .filter(Objects::nonNull)
                .max(Comparable::compareTo)
                .ifPresent(newest -> {
                    cursor.advanceTo(newest.toInstant(ZoneOffset.UTC));
                    cursorRepository.save(cursor);
                });

        return postings.stream()
                .map(normalizer::normalize)
                .flatMap(Optional::stream)
                .toList();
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
