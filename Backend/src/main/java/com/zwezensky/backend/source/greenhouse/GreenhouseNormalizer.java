package com.zwezensky.backend.source.greenhouse;

import com.zwezensky.backend.job.Job;
import com.zwezensky.backend.job.JobSource;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.parser.Parser;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Component
public class GreenhouseNormalizer {

    // "$185,000" or "$185,000 USD". Other currencies don't match, so they're ignored.
    private static final Pattern US_DOLLARS = Pattern.compile("\\$([\\d,]+)(?:\\.\\d{2})?(?:\\s*USD)?");
    // Smaller amounts are hourly rates, which can't be compared with an annual pay floor.
    private static final int MIN_ANNUAL_PAY = 10_000;

    /** Returns empty when the posting has no title or URL, since a Job requires both. */
    public Optional<Job> normalize(GreenhouseResponse.Posting posting, String boardSlug) {
        String title = blankToNull(posting.title());
        String url = blankToNull(posting.absoluteUrl());
        if (title == null || url == null) {
            return Optional.empty();
        }

        String company = Optional.ofNullable(blankToNull(posting.companyName())).orElse(boardSlug);
        String location = posting.location() == null ? null : blankToNull(posting.location().name());
        Instant postedAt = posting.firstPublished() == null ? null : posting.firstPublished().toInstant();
        Optional<Document> content = parseContent(posting.content());
        Optional<PayRange> pay = content.flatMap(GreenhouseNormalizer::payRange);

        return Optional.of(new Job(
                JobSource.GREENHOUSE,
                String.valueOf(posting.id()),
                company,
                title,
                location,
                isRemote(location),
                pay.map(PayRange::min).orElse(null),
                pay.map(PayRange::max).orElse(null),
                postedAt,
                url,
                content.flatMap(GreenhouseNormalizer::toPlainText).orElse(null)));
    }

    static boolean isRemote(String location) {
        return location != null && location.toLowerCase(Locale.ROOT).contains("remote");
    }

    // Greenhouse escapes the HTML once more (&lt;p&gt;, &amp;nbsp;), so unescape before parsing.
    private static Optional<Document> parseContent(String escapedHtml) {
        if (escapedHtml == null || escapedHtml.isBlank()) {
            return Optional.empty();
        }
        return Optional.of(Jsoup.parse(Parser.unescapeEntities(escapedHtml, false)));
    }

    private static Optional<String> toPlainText(Document content) {
        String text = content.text().replace('\u00a0', ' ').strip();
        return text.isEmpty() ? Optional.empty() : Optional.of(text);
    }

    /**
     * Greenhouse's pay transparency block: one div.pay-range per pay zone, each holding a min span,
     * a divider span, and a max span. Several zones combine into the lowest min and highest max.
     */
    private static Optional<PayRange> payRange(Document content) {
        return content.select(".pay-range").stream()
                .map(GreenhouseNormalizer::annualUsdRange)
                .flatMap(Optional::stream)
                .reduce((a, b) -> new PayRange(Math.min(a.min(), b.min()), Math.max(a.max(), b.max())));
    }

    private static Optional<PayRange> annualUsdRange(Element payRange) {
        List<Integer> amounts = payRange.select("span:not(.divider)").stream()
                .map(span -> annualUsd(span.text()))
                .flatMap(Optional::stream)
                .toList();
        return amounts.size() == 2 ? Optional.of(new PayRange(amounts.get(0), amounts.get(1))) : Optional.empty();
    }

    private static Optional<Integer> annualUsd(String text) {
        Matcher matcher = US_DOLLARS.matcher(text.strip());
        if (!matcher.matches()) {
            return Optional.empty();
        }
        int dollars = Integer.parseInt(matcher.group(1).replace(",", ""));
        return dollars >= MIN_ANNUAL_PAY ? Optional.of(dollars) : Optional.empty();
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.strip();
    }

    private record PayRange(int min, int max) {
    }
}
