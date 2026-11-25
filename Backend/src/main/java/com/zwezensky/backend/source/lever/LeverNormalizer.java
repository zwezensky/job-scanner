package com.zwezensky.backend.source.lever;

import com.zwezensky.backend.job.Job;
import com.zwezensky.backend.job.JobSource;
import com.zwezensky.backend.source.PayRange;
import com.zwezensky.backend.source.PostingText;
import com.zwezensky.backend.source.UsdSalaryParser;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Collectors;

import static com.zwezensky.backend.source.PostingText.blankToNull;
import static com.zwezensky.backend.source.PostingText.htmlToText;

@Component
public class LeverNormalizer {

    /**
     * Returns empty when the posting has no title or URL, since a Job requires both.
     * Lever has no company name field, so it comes from the watchlist.
     */
    public Optional<Job> normalize(LeverPosting posting, String companyName) {
        String title = blankToNull(posting.text());
        String url = blankToNull(posting.hostedUrl());
        if (title == null || url == null) {
            return Optional.empty();
        }

        boolean remote = "remote".equalsIgnoreCase(posting.workplaceType());
        Instant postedAt = posting.createdAt() == null ? null : Instant.ofEpochMilli(posting.createdAt());
        Optional<PayRange> pay = payRange(posting);

        return Optional.of(new Job(
                JobSource.LEVER,
                posting.id(),
                companyName,
                title,
                location(posting, remote),
                remote,
                pay.map(PayRange::min).orElse(null),
                pay.map(PayRange::max).orElse(null),
                postedAt,
                url,
                description(posting)));
    }

    /**
     * Lever keeps a city on remote postings ("New York, NY") and puts the remote part in
     * workplaceType, so "Remote" and the country are added to let the location filter see both.
     */
    static String location(LeverPosting posting, boolean remote) {
        String location = posting.categories() == null ? null : blankToNull(posting.categories().location());
        if (remote == false || (location != null && location.toLowerCase(Locale.ROOT).contains("remote"))) {
            return location;
        }
        String country = blankToNull(posting.country());
        return "Remote"
                + (location == null ? "" : " - " + location)
                + (country == null ? "" : " (" + country + ")");
    }

    // The structured range is rarely filled in, so US postings fall back to the range written in the closing section.
    private static Optional<PayRange> payRange(LeverPosting posting) {
        LeverPosting.SalaryRange salary = posting.salaryRange();
        if (salary != null && salary.min() != null && salary.max() != null
                && "USD".equalsIgnoreCase(salary.currency())
                && "per-year-salary".equalsIgnoreCase(salary.interval())) {
            return Optional.of(new PayRange(salary.min(), salary.max()));
        }
        String additional = blankToNull(posting.additionalPlain());
        if (additional == null || "US".equalsIgnoreCase(posting.country()) == false) {
            return Optional.empty();
        }
        return UsdSalaryParser.findAnnualRange(additional);
    }

    // descriptionPlain is only the opening; the requirements live in the titled lists.
    private static String description(LeverPosting posting) {
        List<String> parts = new ArrayList<>();
        parts.add(posting.descriptionPlain());
        if (posting.lists() != null) {
            for (LeverPosting.Section section : posting.lists()) {
                parts.add(section.text());
                parts.add(htmlToText(section.content()));
            }
        }
        parts.add(posting.additionalPlain());
        return blankToNull(parts.stream()
                .map(PostingText::blankToNull)
                .filter(Objects::nonNull)
                .collect(Collectors.joining("\n\n")));
    }
}
