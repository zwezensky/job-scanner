package com.zwezensky.backend.source.lever;

import com.zwezensky.backend.job.Job;
import com.zwezensky.backend.job.JobSource;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

class LeverNormalizerTest {

    private final LeverNormalizer normalizer = new LeverNormalizer();

    @Test
    void mapsPostingFieldsOntoJob() {
        Job job = normalizer.normalize(posting().build(), "Spotify").orElseThrow();

        assertThat(job.getSource()).isEqualTo(JobSource.LEVER);
        assertThat(job.getExternalId()).isEqualTo("2a55d6c9-c564-443a-be3e-a3851db5a93b");
        assertThat(job.getCompany()).isEqualTo("Spotify");
        assertThat(job.getTitle()).isEqualTo("Senior Backend Engineer");
        assertThat(job.getLocation()).isEqualTo("Denver, CO");
        assertThat(job.isRemote()).isFalse();
        assertThat(job.getUrl()).isEqualTo("https://jobs.lever.co/spotify/2a55d6c9");
        assertThat(job.getPostedAt()).isEqualTo(Instant.parse("2026-11-20T22:09:22.768Z"));
    }

    @ParameterizedTest
    @CsvSource(nullValues = "NULL", value = {
            "remote, 'New York, NY', US, 'Remote - New York, NY (US)'",
            "remote, North America, US, Remote - North America (US)",
            "remote, NULL, US, Remote (US)",
            "remote, 'New York, NY', NULL, 'Remote - New York, NY'",
            "remote, Remote - US, US, Remote - US",
            "hybrid, 'New York, NY', US, 'New York, NY'",
            "onsite, NULL, US, NULL"
    })
    void addsRemoteAndCountryToRemoteLocations(String workplaceType, String location, String country, String expected) {
        Job job = normalizer.normalize(posting()
                .workplaceType(workplaceType).location(location).country(country).build(), "acme").orElseThrow();

        assertThat(job.getLocation()).isEqualTo(expected);
        assertThat(job.isRemote()).isEqualTo("remote".equals(workplaceType));
    }

    @Test
    void prefersStructuredSalaryRange() {
        Job job = normalizer.normalize(posting()
                .salaryRange(new LeverPosting.SalaryRange(150_000, 190_000, "USD", "per-year-salary"))
                .additionalPlain("The salary range is $100,000 - $120,000/year.")
                .build(), "acme").orElseThrow();

        assertThat(job.getPayMin()).isEqualTo(150_000);
        assertThat(job.getPayMax()).isEqualTo(190_000);
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
            "The estimated salary range for this position is $135,000 - $200,000/year. | 135000 | 200000",
            "Base pay: $150,000–$190,000 USD, plus equity | 150000 | 190000",
            "Pay is $140,000 to 180,000 plus equity | 140000 | 180000",
            "Up to $5,000 signing bonus. Salary $160,000.00 – $210,000.00 | 160000 | 210000"
    })
    void readsPayRangeFromClosingText(String additionalPlain, int expectedMin, int expectedMax) {
        Job job = normalizer.normalize(posting().additionalPlain(additionalPlain).build(), "acme").orElseThrow();

        assertThat(job.getPayMin()).isEqualTo(expectedMin);
        assertThat(job.getPayMax()).isEqualTo(expectedMax);
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
            "Pay is $12,000 - $16,000/month | US",
            "Pay is $45 - $60 per hour | US",
            "Benefits include a $5,000 learning budget. | US",
            "The salary range is $150,000 - $190,000/year. | CA"
    })
    void ignoresNonAnnualAndNonUsPay(String additionalPlain, String country) {
        Job job = normalizer.normalize(posting().additionalPlain(additionalPlain).country(country).build(), "acme")
                .orElseThrow();

        assertThat(job.getPayMin()).isNull();
        assertThat(job.getPayMax()).isNull();
    }

    @Test
    void ignoresHourlyStructuredSalaryRange() {
        Job job = normalizer.normalize(posting()
                .salaryRange(new LeverPosting.SalaryRange(45, 60, "USD", "per-hour-wage")).build(), "acme").orElseThrow();

        assertThat(job.getPayMin()).isNull();
        assertThat(job.getPayMax()).isNull();
    }

    @Test
    void buildsDescriptionFromEverySection() {
        Job job = normalizer.normalize(posting()
                .descriptionPlain("We build audio.")
                .lists(List.of(
                        new LeverPosting.Section("What you'll need", "<div><p>• Java&nbsp;and React</p><p>• 8+ years</p></div>"),
                        new LeverPosting.Section("Nice to have", "")))
                .additionalPlain("Salary: $150,000 - $190,000/year")
                .build(), "acme").orElseThrow();

        assertThat(job.getDescription()).isEqualTo("""
                We build audio.

                What you'll need

                • Java and React

                • 8+ years

                Nice to have

                Salary: $150,000 - $190,000/year""");
    }

    @Test
    void handlesMissingOptionalFields() {
        var posting = new LeverPosting("id-1", "Engineer", null, null, null, null,
                "https://jobs.lever.co/acme/1", null, null, null, null);

        Job job = normalizer.normalize(posting, "acme").orElseThrow();

        assertThat(job.getLocation()).isNull();
        assertThat(job.isRemote()).isFalse();
        assertThat(job.getPostedAt()).isNull();
        assertThat(job.getPayMin()).isNull();
        assertThat(job.getDescription()).isNull();
    }

    @Test
    void skipsPostingWithoutTitleOrUrl() {
        assertThat(normalizer.normalize(posting().title(" ").build(), "acme")).isEqualTo(Optional.empty());
        assertThat(normalizer.normalize(posting().url(null).build(), "acme")).isEqualTo(Optional.empty());
    }

    private static PostingBuilder posting() {
        return new PostingBuilder();
    }

    // A US onsite posting in Denver; each test changes only the fields it's about.
    private static final class PostingBuilder {
        private String title = "Senior Backend Engineer";
        private String location = "Denver, CO";
        private String workplaceType = "onsite";
        private String country = "US";
        private String url = "https://jobs.lever.co/spotify/2a55d6c9";
        private String descriptionPlain = "Build things.";
        private List<LeverPosting.Section> lists = List.of();
        private String additionalPlain;
        private LeverPosting.SalaryRange salaryRange;

        PostingBuilder title(String value) { title = value; return this; }
        PostingBuilder location(String value) { location = value; return this; }
        PostingBuilder workplaceType(String value) { workplaceType = value; return this; }
        PostingBuilder country(String value) { country = value; return this; }
        PostingBuilder url(String value) { url = value; return this; }
        PostingBuilder descriptionPlain(String value) { descriptionPlain = value; return this; }
        PostingBuilder lists(List<LeverPosting.Section> value) { lists = value; return this; }
        PostingBuilder additionalPlain(String value) { additionalPlain = value; return this; }
        PostingBuilder salaryRange(LeverPosting.SalaryRange value) { salaryRange = value; return this; }

        LeverPosting build() {
            return new LeverPosting("2a55d6c9-c564-443a-be3e-a3851db5a93b", title,
                    new LeverPosting.Categories(location), workplaceType, country, 1795212562768L,
                    url, descriptionPlain, lists, additionalPlain, salaryRange);
        }
    }
}
