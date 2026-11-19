package com.zwezensky.backend.source.greenhouse;

import com.zwezensky.backend.job.Job;
import com.zwezensky.backend.job.JobSource;
import org.jsoup.Jsoup;
import org.jsoup.parser.Parser;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.Locale;
import java.util.Optional;

@Component
public class GreenhouseNormalizer {

    /**
     * Returns empty when the posting has no title or URL, since a Job requires both.
     * Pay is always null: the list endpoint doesn't include it.
     */
    public Optional<Job> normalize(GreenhouseResponse.Posting posting, String boardSlug) {
        String title = blankToNull(posting.title());
        String url = blankToNull(posting.absoluteUrl());
        if (title == null || url == null) {
            return Optional.empty();
        }

        String company = Optional.ofNullable(blankToNull(posting.companyName())).orElse(boardSlug);
        String location = posting.location() == null ? null : blankToNull(posting.location().name());
        Instant postedAt = posting.firstPublished() == null ? null : posting.firstPublished().toInstant();

        return Optional.of(new Job(
                JobSource.GREENHOUSE,
                String.valueOf(posting.id()),
                company,
                title,
                location,
                isRemote(location),
                null,
                null,
                postedAt,
                url,
                toPlainText(posting.content())));
    }

    static boolean isRemote(String location) {
        return location != null && location.toLowerCase(Locale.ROOT).contains("remote");
    }

    // Greenhouse escapes the HTML once more (&lt;p&gt;, &amp;nbsp;), so unescape before parsing.
    static String toPlainText(String escapedHtml) {
        if (escapedHtml == null || escapedHtml.isBlank()) {
            return null;
        }
        String html = Parser.unescapeEntities(escapedHtml, false);
        String text = Jsoup.parse(html).text().replace(' ', ' ').strip();
        return text.isEmpty() ? null : text;
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.strip();
    }
}
