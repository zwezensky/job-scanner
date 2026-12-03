package com.zwezensky.backend.source.ashby;

import com.zwezensky.backend.job.Job;
import com.zwezensky.backend.job.JobSource;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

class AshbyNormalizerTest {

    private static final String POSTING_ID = "34413f8d-26bf-4bbc-8ade-eb309a0e2245";
    private static final String URL = "https://jobs.ashbyhq.com/ramp/" + POSTING_ID;

    private final AshbyNormalizer normalizer = new AshbyNormalizer();

    @Test
    void mapsPostingFieldsOntoJob() {
        var posting = new AshbyJobBoard.Posting(POSTING_ID, " Senior Software Engineer ", "Denver, CO", null, null,
                "OnSite", true, OffsetDateTime.parse("2026-11-20T17:12:35.753+00:00"), URL, "We build cards.",
                new AshbyJobBoard.Compensation(List.of(
                        new AshbyJobBoard.SummaryComponent("Salary", "1 YEAR", "USD", 180_000.0, 240_000.0))));

        Job job = normalizer.normalize(posting, "Ramp").orElseThrow();

        assertThat(job.getSource()).isEqualTo(JobSource.ASHBY);
        assertThat(job.getExternalId()).isEqualTo(POSTING_ID);
        assertThat(job.getCompany()).isEqualTo("Ramp");
        assertThat(job.getTitle()).isEqualTo("Senior Software Engineer");
        assertThat(job.getLocation()).isEqualTo("Denver, CO");
        assertThat(job.isRemote()).isFalse();
        assertThat(job.getPayMin()).isEqualTo(180_000);
        assertThat(job.getPayMax()).isEqualTo(240_000);
        assertThat(job.getPostedAt()).isEqualTo(Instant.parse("2026-11-20T17:12:35.753Z"));
        assertThat(job.getUrl()).isEqualTo(URL);
        assertThat(job.getDescription()).isEqualTo("We build cards.");
    }

    @Test
    void joinsPrimaryAndSecondaryLocations() {
        Job job = normalize("Hybrid", "New York, NY (HQ)", List.of("San Francisco, CA", "New York, NY (HQ)"), "USA");

        assertThat(job.getLocation()).isEqualTo("New York, NY (HQ); San Francisco, CA");
        assertThat(job.isRemote()).isFalse();
    }

    @Test
    void hybridJobWithRemoteLocationIsRemote() {
        Job job = normalize("Hybrid", "New York, NY (HQ)", List.of("Remote (US)"), "USA");

        assertThat(job.getLocation()).isEqualTo("New York, NY (HQ); Remote (US)");
        assertThat(job.isRemote()).isTrue();
    }

    @Test
    void remoteJobWithOnlyOfficeLocationsGetsRemoteAndCountry() {
        Job job = normalize("Remote", "New York, NY (HQ)", List.of(), "USA");

        assertThat(job.getLocation()).isEqualTo("Remote - New York, NY (HQ) (USA)");
        assertThat(job.isRemote()).isTrue();
    }

    @Test
    void remoteJobThatSaysRemoteKeepsItsLocation() {
        Job job = normalize("Remote", "Remote (US)", List.of("Remote (Canada)"), "United States");

        assertThat(job.getLocation()).isEqualTo("Remote (US); Remote (Canada)");
        assertThat(job.isRemote()).isTrue();
    }

    @Test
    void handlesMissingOptionalFields() {
        var posting = new AshbyJobBoard.Posting(POSTING_ID, "Engineer", null, null, null,
                null, null, null, URL, null, null);

        Job job = normalizer.normalize(posting, "Ramp").orElseThrow();

        assertThat(job.getLocation()).isNull();
        assertThat(job.isRemote()).isFalse();
        assertThat(job.getPostedAt()).isNull();
        assertThat(job.getPayMin()).isNull();
        assertThat(job.getDescription()).isNull();
    }

    @Test
    void skipsUnlistedPostingsAndPostingsWithoutTitleOrUrl() {
        var unlisted = new AshbyJobBoard.Posting(POSTING_ID, "Engineer", null, null, null,
                null, false, null, URL, null, null);
        var noTitle = new AshbyJobBoard.Posting(POSTING_ID, " ", null, null, null,
                null, true, null, URL, null, null);
        var noUrl = new AshbyJobBoard.Posting(POSTING_ID, "Engineer", null, null, null,
                null, true, null, null, null, null);

        assertThat(normalizer.normalize(unlisted, "Ramp")).isEqualTo(Optional.empty());
        assertThat(normalizer.normalize(noTitle, "Ramp")).isEqualTo(Optional.empty());
        assertThat(normalizer.normalize(noUrl, "Ramp")).isEqualTo(Optional.empty());
    }

    private Job normalize(String workplaceType, String location, List<String> secondaryLocations, String country) {
        var posting = new AshbyJobBoard.Posting(POSTING_ID, "Senior Software Engineer", location,
                secondaryLocations.stream().map(AshbyJobBoard.SecondaryLocation::new).toList(),
                new AshbyJobBoard.Address(new AshbyJobBoard.PostalAddress(country)),
                workplaceType, true, null, URL, null, null);
        return normalizer.normalize(posting, "Ramp").orElseThrow();
    }
}
