package com.zwezensky.backend.source.hirebase;

import com.zwezensky.backend.job.Job;
import com.zwezensky.backend.job.JobSource;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

class HirebaseNormalizerTest {

    private static final HirebaseGeoLocation UNITED_STATES = new HirebaseGeoLocation(null, null, "United States");
    private static final HirebaseGeoLocation DENVER = new HirebaseGeoLocation("Denver", "Colorado", "United States");

    private final HirebaseNormalizer normalizer = new HirebaseNormalizer();

    @Test
    void mapsPostingFieldsOntoJob() {
        Job job = normalizer.normalize(posting().build()).orElseThrow();

        assertThat(job.getSource()).isEqualTo(JobSource.HIREBASE);
        assertThat(job.getExternalId()).isEqualTo("6b0090c659724cf011a48d19");
        assertThat(job.getCompany()).isEqualTo("SentiLink");
        assertThat(job.getTitle()).isEqualTo("Senior Product Engineer");
        assertThat(job.getUrl()).isEqualTo("https://jobs.ashbyhq.com/sentilink/d409a012");
        assertThat(job.getLocation()).isEqualTo("Remote - United States");
        assertThat(job.isRemote()).isTrue();
        assertThat(job.getPayMin()).isEqualTo(180_000);
        assertThat(job.getPayMax()).isEqualTo(230_000);
        assertThat(job.getPostedAt()).isEqualTo(Instant.parse("2026-11-20T23:59:59.999999999Z"));
    }

    @Test
    void addsRemotePrefixAndListsEveryPlace() {
        assertThat(HirebaseNormalizer.location(List.of(UNITED_STATES), true)).isEqualTo("Remote - United States");
        assertThat(HirebaseNormalizer.location(List.of(), true)).isEqualTo("Remote");
        assertThat(HirebaseNormalizer.location(List.of(new HirebaseGeoLocation("New York", "New York", "United States"), DENVER), false))
                .isEqualTo("New York, New York, United States; Denver, Colorado, United States");
        assertThat(HirebaseNormalizer.location(null, false)).isNull();
    }

    @Test
    void readsRemoteFromLocationType() {
        Job job = normalizer.normalize(posting().locationType("Hybrid").locations(List.of(DENVER)).build()).orElseThrow();

        assertThat(job.isRemote()).isFalse();
        assertThat(job.getLocation()).isEqualTo("Denver, Colorado, United States");
    }

    @ParameterizedTest
    @CsvSource(nullValues = "NULL", value = {
            "USD, yearly, 180000",
            "USD, year, 180000",
            "USD, hourly, NULL",
            "USD, monthly, NULL",
            "CAD, yearly, NULL",
            "USD, NULL, NULL"
    })
    void keepsOnlyAnnualUsdPay(String currency, String period, Integer expectedMin) {
        Job job = normalizer.normalize(posting()
                .salaryRange(new HirebaseSearchResponse.SalaryRange(180_000.0, 230_000.0, currency, period)).build()).orElseThrow();

        assertThat(job.getPayMin()).isEqualTo(expectedMin);
    }

    @Test
    void roundsFractionalPay() {
        Job job = normalizer.normalize(posting()
                .salaryRange(new HirebaseSearchResponse.SalaryRange(129_300.4, 177_799.6, "USD", "yearly")).build()).orElseThrow();

        assertThat(job.getPayMin()).isEqualTo(129_300);
        assertThat(job.getPayMax()).isEqualTo(177_800);
    }

    @Test
    void fallsBackToFirstIngestedWhenNoPostedDate() {
        Job job = normalizer.normalize(posting().datePosted(null).build()).orElseThrow();

        assertThat(job.getPostedAt()).isEqualTo(Instant.parse("2026-11-20T18:26:14.078Z"));
    }

    @Test
    void prefersFullDescriptionOverShortenedOne() {
        Job full = normalizer.normalize(posting()
                .description("<h2>Role Overview</h2><p>Short</p>")
                .descriptionRaw("<p>Java&nbsp;and React</p><ul><li>8+ years</li></ul>").build()).orElseThrow();
        Job shortened = normalizer.normalize(posting()
                .description("<h2>Role Overview</h2><p>Short</p>")
                .descriptionRaw(" ").build()).orElseThrow();

        assertThat(full.getDescription()).isEqualTo("Java and React\n\n- 8+ years");
        assertThat(shortened.getDescription()).isEqualTo("Role Overview\n\nShort");
    }

    @Test
    void handlesMissingOptionalFields() {
        Job job = normalizer.normalize(new HirebaseSearchResponse.Posting("id-1", "Engineer", "Acme",
                "https://example.com/1", null, null, null, null, null, null, null)).orElseThrow();

        assertThat(job.getLocation()).isNull();
        assertThat(job.isRemote()).isFalse();
        assertThat(job.getPayMin()).isNull();
        assertThat(job.getPostedAt()).isNull();
        assertThat(job.getDescription()).isNull();
    }

    @Test
    void skipsPostingWithoutTitleCompanyOrUrl() {
        assertThat(normalizer.normalize(posting().title(" ").build())).isEqualTo(Optional.empty());
        assertThat(normalizer.normalize(posting().company(null).build())).isEqualTo(Optional.empty());
        assertThat(normalizer.normalize(posting().url(null).build())).isEqualTo(Optional.empty());
    }

    private static PostingBuilder posting() {
        return new PostingBuilder();
    }

    // Based on a real remote US posting; each test changes only the fields it's about.
    private static final class PostingBuilder {
        private String title = "Senior Product Engineer";
        private String company = "SentiLink";
        private String url = "https://jobs.ashbyhq.com/sentilink/d409a012";
        private String locationType = "Remote";
        private List<HirebaseGeoLocation> locations = List.of(UNITED_STATES);
        private HirebaseSearchResponse.SalaryRange salaryRange =
                new HirebaseSearchResponse.SalaryRange(180_000.0, 230_000.0, "USD", "yearly");
        private LocalDate datePosted = LocalDate.parse("2026-11-20");
        private String description = "<p>Shortened</p>";
        private String descriptionRaw = "<p>Full</p>";

        PostingBuilder title(String value) { title = value; return this; }
        PostingBuilder company(String value) { company = value; return this; }
        PostingBuilder url(String value) { url = value; return this; }
        PostingBuilder locationType(String value) { locationType = value; return this; }
        PostingBuilder locations(List<HirebaseGeoLocation> value) { locations = value; return this; }
        PostingBuilder salaryRange(HirebaseSearchResponse.SalaryRange value) { salaryRange = value; return this; }
        PostingBuilder datePosted(LocalDate value) { datePosted = value; return this; }
        PostingBuilder description(String value) { description = value; return this; }
        PostingBuilder descriptionRaw(String value) { descriptionRaw = value; return this; }

        HirebaseSearchResponse.Posting build() {
            return new HirebaseSearchResponse.Posting("6b0090c659724cf011a48d19", title, company, url,
                    locationType, locations, salaryRange, datePosted,
                    LocalDateTime.parse("2026-11-20T18:26:14.078"), description, descriptionRaw);
        }
    }
}
