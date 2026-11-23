package com.zwezensky.backend.source.hirebase;

import com.zwezensky.backend.filter.FilterProperties;
import com.zwezensky.backend.job.Job;
import com.zwezensky.backend.source.JobSourceFetcher;
import com.zwezensky.backend.source.SourceCursor;
import com.zwezensky.backend.source.SourceCursorRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Stream;

/**
 * Hirebase charges per job returned, so each search keeps a cursor and asks only for jobs
 * it hasn't seen. The search reuses the title and pay filter settings, so quota isn't spent
 * on jobs those filters would reject; the filters still run afterward as the final check.
 */
@Component
public class HirebaseFetcher implements JobSourceFetcher {

    private static final Logger log = LoggerFactory.getLogger(HirebaseFetcher.class);

    private final HirebaseProperties properties;
    private final FilterProperties filterProperties;
    private final HirebaseClient client;
    private final HirebaseNormalizer normalizer;
    private final SourceCursorRepository cursorRepository;
    private final Clock clock;

    public HirebaseFetcher(HirebaseProperties properties,
                           FilterProperties filterProperties,
                           HirebaseClient client,
                           HirebaseNormalizer normalizer,
                           SourceCursorRepository cursorRepository,
                           Clock clock) {
        this.properties = properties;
        this.filterProperties = filterProperties;
        this.client = client;
        this.normalizer = normalizer;
        this.cursorRepository = cursorRepository;
        this.clock = clock;
    }

    @Override
    public List<Job> fetchJobs() {
        if (properties.apiKey() == null || properties.apiKey().isBlank()) {
            log.info("HIREBASE_API_KEY isn't set, so the Hirebase searches are skipped");
            return List.of();
        }
        return properties.searches().stream()
                .flatMap(search -> runSearch(search).stream())
                .toList();
    }

    /**
     * The cursor moves as soon as the jobs are fetched, before they're stored. If the run
     * failed after this point, those jobs would be skipped; that's accepted, since it takes
     * a database failure and loses at most one run's Hirebase jobs.
     */
    private List<Job> runSearch(HirebaseProperties.Search search) {
        String cursorName = "hirebase." + search.name();
        // A new search starts as far back as the recency filter reaches.
        SourceCursor cursor = cursorRepository.findById(cursorName)
                .orElseGet(() -> new SourceCursor(cursorName, clock.instant().minus(filterProperties.maxAge())));

        List<HirebaseSearchResponse.Posting> postings = client.search(search.name(), requestFor(search, cursor.getLastSeenAt()));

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

    private HirebaseSearchRequest requestFor(HirebaseProperties.Search search, Instant lastSeenAt) {
        return new HirebaseSearchRequest(
                jobTitles(),
                properties.technologySlugs(),
                search.locationTypes(),
                search.geoLocations(),
                new HirebaseSearchRequest.Salary(filterProperties.payFloor()),
                "true",
                true,
                lastSeenAt.plusMillis(1).toString(),
                "first_ingested",
                "asc",
                "true",
                search.limit());
    }

    private List<String> jobTitles() {
        List<String> titles = new ArrayList<>(filterProperties.titleKeywords());
        Stream.ofNullable(filterProperties.excludedTitleWords())
                .flatMap(List::stream)
                .map(word -> "-" + word)
                .forEach(titles::add);
        return titles;
    }
}
