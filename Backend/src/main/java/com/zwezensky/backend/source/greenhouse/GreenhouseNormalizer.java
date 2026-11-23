package com.zwezensky.backend.source.greenhouse;

import com.zwezensky.backend.job.Job;
import com.zwezensky.backend.job.JobSource;
import com.zwezensky.backend.source.PayRange;
import com.zwezensky.backend.source.PostingText;
import com.zwezensky.backend.source.UsdSalaryParser;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.parser.Parser;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

import static com.zwezensky.backend.source.PostingText.blankToNull;

@Component
public class GreenhouseNormalizer {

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
                content.map(PostingText::textOf).orElse(null)));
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

    /**
     * Greenhouse's pay transparency block: one div.pay-range per pay zone, each holding a min span,
     * a divider span, and a max span. Several zones combine into the lowest min and highest max.
     */
    private static Optional<PayRange> payRange(Document content) {
        return content.select(".pay-range").stream()
                .map(GreenhouseNormalizer::annualUsdRange)
                .flatMap(Optional::stream)
                .reduce(PayRange::widenedBy);
    }

    private static Optional<PayRange> annualUsdRange(Element payRange) {
        List<Integer> amounts = payRange.select("span:not(.divider)").stream()
                .map(span -> UsdSalaryParser.parseAnnualAmount(span.text()))
                .flatMap(Optional::stream)
                .toList();
        return amounts.size() == 2 ? Optional.of(new PayRange(amounts.get(0), amounts.get(1))) : Optional.empty();
    }
}
