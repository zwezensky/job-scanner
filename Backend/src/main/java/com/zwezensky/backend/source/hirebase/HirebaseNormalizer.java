package com.zwezensky.backend.source.hirebase;

import com.zwezensky.backend.job.Job;
import com.zwezensky.backend.job.JobSource;
import com.zwezensky.backend.source.PayRange;
import com.zwezensky.backend.source.PostingText;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.time.LocalTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static com.zwezensky.backend.source.PostingText.blankToNull;
import static com.zwezensky.backend.source.PostingText.htmlToText;

@Component
public class HirebaseNormalizer {

    private static final Set<String> YEARLY_PERIODS = Set.of("yearly", "year");

    /** Returns empty when the posting has no title, company, or URL, since a Job requires all three. */
    public Optional<Job> normalize(HirebaseSearchResponse.Posting posting) {
        String title = blankToNull(posting.jobTitle());
        String company = blankToNull(posting.companyName());
        String url = blankToNull(posting.applicationLink());
        if (title == null || company == null || url == null) {
            return Optional.empty();
        }

        boolean remote = "remote".equalsIgnoreCase(posting.locationType());
        Optional<PayRange> pay = payRange(posting.salaryRange());

        return Optional.of(new Job(
                JobSource.HIREBASE,
                posting.id(),
                company,
                title,
                location(posting.locations(), remote),
                remote,
                pay.map(PayRange::min).orElse(null),
                pay.map(PayRange::max).orElse(null),
                postedAt(posting),
                url,
                description(posting)));
    }

    /**
     * Every listed place, so a job in New York and Denver still matches a Colorado filter.
     * Remote jobs get a "Remote - " prefix, so the location filter sees the remote part and the country together.
     */
    static String location(List<HirebaseGeoLocation> locations, boolean remote) {
        String places = locations == null ? null : blankToNull(locations.stream()
                .filter(Objects::nonNull)
                .map(HirebaseNormalizer::place)
                .filter(Objects::nonNull)
                .collect(Collectors.joining("; ")));
        if (remote == false) {
            return places;
        }
        return places == null ? "Remote" : "Remote - " + places;
    }

    private static String place(HirebaseGeoLocation location) {
        return blankToNull(Stream.of(location.city(), location.region(), location.country())
                .map(PostingText::blankToNull)
                .filter(Objects::nonNull)
                .collect(Collectors.joining(", ")));
    }

    // Monthly or hourly pay can't be compared with an annual floor, so it's left out.
    private static Optional<PayRange> payRange(HirebaseSearchResponse.SalaryRange salary) {
        if (salary == null || salary.min() == null || salary.max() == null
                || "USD".equalsIgnoreCase(salary.currency()) == false
                || salary.period() == null || YEARLY_PERIODS.contains(salary.period().toLowerCase(Locale.ROOT)) == false) {
            return Optional.empty();
        }
        return Optional.of(new PayRange((int) Math.round(salary.min()), (int) Math.round(salary.max())));
    }

    // Hirebase gives a date only, so the job counts as posted at the end of that day in UTC: the latest
    // it could have been, so the recency filter rejects only jobs that are surely too old.
    private static Instant postedAt(HirebaseSearchResponse.Posting posting) {
        if (posting.datePosted() != null) {
            return posting.datePosted().atTime(LocalTime.MAX).toInstant(ZoneOffset.UTC);
        }
        return posting.firstIngested() == null ? null : posting.firstIngested().toInstant(ZoneOffset.UTC);
    }

    // The full description is needed for the required-keyword filter; the shortened one is a fallback.
    private static String description(HirebaseSearchResponse.Posting posting) {
        String full = htmlToText(posting.descriptionRaw());
        return full != null ? full : htmlToText(posting.description());
    }
}
