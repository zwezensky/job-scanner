package com.zwezensky.backend.source.greenhouse;

import com.zwezensky.backend.job.Job;
import com.zwezensky.backend.job.JobSource;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

class GreenhouseNormalizerTest {

    private final GreenhouseNormalizer normalizer = new GreenhouseNormalizer();

    @Test
    void mapsPostingFieldsOntoJob() {
        var posting = posting("Senior Software Engineer", "US-Remote",
                "https://stripe.com/jobs/1", OffsetDateTime.parse("2026-09-09T10:50:29-04:00"),
                "&lt;p&gt;Build things&lt;/p&gt;");

        Job job = normalizer.normalize(posting, "Stripe").orElseThrow();

        assertThat(job.getSource()).isEqualTo(JobSource.GREENHOUSE);
        assertThat(job.getExternalId()).isEqualTo("42");
        assertThat(job.getCompany()).isEqualTo("Stripe");
        assertThat(job.getTitle()).isEqualTo("Senior Software Engineer");
        assertThat(job.getLocation()).isEqualTo("US-Remote");
        assertThat(job.isRemote()).isTrue();
        assertThat(job.getUrl()).isEqualTo("https://stripe.com/jobs/1");
        assertThat(job.getPostedAt()).isEqualTo(Instant.parse("2026-09-09T14:50:29Z"));
        assertThat(job.getPayMin()).isNull();
        assertThat(job.getPayMax()).isNull();
    }

    @Test
    void turnsEscapedHtmlIntoPlainText() {
        String content = "&lt;h2&gt;&lt;strong&gt;About us&lt;/strong&gt;&lt;/h2&gt;"
                + "&lt;p&gt;Java &amp;amp; React,&amp;nbsp;remote&lt;/p&gt;"
                + "&lt;ul&gt;\n&lt;li&gt;5+ years&lt;/li&gt;\n&lt;li&gt;&lt;p&gt;SQL&lt;br&gt;or similar&lt;/p&gt;&lt;/li&gt;\n&lt;/ul&gt;";

        assertThat(jobWithContent(content).getDescription())
                .isEqualTo("About us\n\nJava & React, remote\n\n- 5+ years\n- SQL\nor similar");
    }

    @Test
    void readsPayFromPayRangeBlock() {
        Job job = jobWithContent(payRanges("$115,000", "$185,000 USD"));

        assertThat(job.getPayMin()).isEqualTo(115_000);
        assertThat(job.getPayMax()).isEqualTo(185_000);
    }

    @Test
    void combinesPayZonesIntoWidestRange() {
        Job job = jobWithContent(payRanges("$140,000", "$190,000 USD", "$160,000", "$215,000 USD"));

        assertThat(job.getPayMin()).isEqualTo(140_000);
        assertThat(job.getPayMax()).isEqualTo(215_000);
    }

    @ParameterizedTest
    @CsvSource({
            "$45, $60 USD",
            "$150,000 CAD, $190,000 CAD",
            "€80,000, €100,000"
    })
    void ignoresHourlyAndNonUsdPay(String min, String max) {
        Job job = jobWithContent(payRanges(min, max));

        assertThat(job.getPayMin()).isNull();
        assertThat(job.getPayMax()).isNull();
    }

    @ParameterizedTest
    @CsvSource(nullValues = "NULL", value = {
            "US-Remote, true",
            "'Chicago, Atlanta, Remote', true",
            "REMOTE, true",
            "'New York, NY', false",
            "NULL, false"
    })
    void detectsRemoteFromLocationText(String location, boolean expected) {
        assertThat(GreenhouseNormalizer.isRemote(location)).isEqualTo(expected);
    }

    @Test
    void handlesMissingOptionalFields() {
        var posting = new GreenhouseResponse.Posting(42, "Engineer", null,
                "https://example.com/1", null, null);

        Job job = normalizer.normalize(posting, "Acme").orElseThrow();

        assertThat(job.getCompany()).isEqualTo("Acme");
        assertThat(job.getLocation()).isNull();
        assertThat(job.isRemote()).isFalse();
        assertThat(job.getPostedAt()).isNull();
        assertThat(job.getDescription()).isNull();
    }

    @Test
    void skipsPostingWithoutTitleOrUrl() {
        var noTitle = posting(" ", "Remote", "https://example.com/1", null, null);
        var noUrl = posting("Engineer", "Remote", null, null, null);

        assertThat(normalizer.normalize(noTitle, "Acme")).isEqualTo(Optional.empty());
        assertThat(normalizer.normalize(noUrl, "Acme")).isEqualTo(Optional.empty());
    }

    private Job jobWithContent(String escapedHtml) {
        return normalizer.normalize(posting("Engineer", "Remote", "https://example.com/1", null, escapedHtml), "Acme")
                .orElseThrow();
    }

    // Greenhouse's pay transparency markup, escaped the way the API sends it. Takes min, max pairs.
    private static String payRanges(String... amounts) {
        StringBuilder html = new StringBuilder("<p>Build things</p><div class=\"pay-input\">");
        for (int i = 0; i < amounts.length; i += 2) {
            html.append("<div class=\"pay-range\"><span>").append(amounts[i])
                    .append("</span><span class=\"divider\">&mdash;</span><span>").append(amounts[i + 1])
                    .append("</span></div>");
        }
        html.append("</div>");
        return html.toString().replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }

    private static GreenhouseResponse.Posting posting(String title, String location,
                                                      String url, OffsetDateTime firstPublished,
                                                      String content) {
        return new GreenhouseResponse.Posting(42, title,
                new GreenhouseResponse.Location(location), url, firstPublished, content);
    }
}
