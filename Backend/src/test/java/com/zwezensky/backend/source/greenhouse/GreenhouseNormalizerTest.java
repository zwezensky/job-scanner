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
        var posting = posting("Stripe", "Senior Software Engineer", "US-Remote",
                "https://stripe.com/jobs/1", OffsetDateTime.parse("2026-09-09T10:50:29-04:00"),
                "&lt;p&gt;Build things&lt;/p&gt;");

        Job job = normalizer.normalize(posting, "stripe").orElseThrow();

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
                + "&lt;ul&gt;&lt;li&gt;5+ years&lt;/li&gt;&lt;/ul&gt;";

        assertThat(GreenhouseNormalizer.toPlainText(content))
                .isEqualTo("About us Java & React, remote 5+ years");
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
        var posting = new GreenhouseResponse.Posting(42, "Engineer", null, null,
                "https://example.com/1", null, null);

        Job job = normalizer.normalize(posting, "acme").orElseThrow();

        assertThat(job.getCompany()).isEqualTo("acme");
        assertThat(job.getLocation()).isNull();
        assertThat(job.isRemote()).isFalse();
        assertThat(job.getPostedAt()).isNull();
        assertThat(job.getDescription()).isNull();
    }

    @Test
    void skipsPostingWithoutTitleOrUrl() {
        var noTitle = posting("Acme", " ", "Remote", "https://example.com/1", null, null);
        var noUrl = posting("Acme", "Engineer", "Remote", null, null, null);

        assertThat(normalizer.normalize(noTitle, "acme")).isEqualTo(Optional.empty());
        assertThat(normalizer.normalize(noUrl, "acme")).isEqualTo(Optional.empty());
    }

    private static GreenhouseResponse.Posting posting(String company, String title, String location,
                                                      String url, OffsetDateTime firstPublished,
                                                      String content) {
        return new GreenhouseResponse.Posting(42, title, company,
                new GreenhouseResponse.Location(location), url, firstPublished, content);
    }
}
