package com.zwezensky.backend.source.ashby;

import com.zwezensky.backend.job.Job;
import com.zwezensky.backend.job.JobSource;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AshbyPayServiceTest {

    private static final String POSTING_ID = "a1b2c3d4-0000-4000-8000-000000000001";
    private static final String OTHER_POSTING_ID = "a1b2c3d4-0000-4000-8000-000000000002";

    private final AshbyClient client = mock(AshbyClient.class);
    private final AshbyPayService service = new AshbyPayService(client);

    @Test
    void fillsMissingPayFromAnnualUsdSalary() {
        when(client.fetchPostings("finni")).thenReturn(List.of(posting(POSTING_ID, salary("USD", "1 YEAR", 140_000.0, 210_000.0))));
        Job job = ashbyJob("finni", POSTING_ID, null, null);

        service.fillMissingPay(List.of(job));

        assertThat(job.getPayMin()).isEqualTo(140_000);
        assertThat(job.getPayMax()).isEqualTo(210_000);
    }

    @Test
    void roundsFractionalSalary() {
        when(client.fetchPostings("finni")).thenReturn(List.of(posting(POSTING_ID, salary("USD", "1 YEAR", 152_499.6, 190_000.4))));
        Job job = ashbyJob("finni", POSTING_ID, null, null);

        service.fillMissingPay(List.of(job));

        assertThat(job.getPayMin()).isEqualTo(152_500);
        assertThat(job.getPayMax()).isEqualTo(190_000);
    }

    @Test
    void keepsPayTheSourceAlreadyFound() {
        Job job = ashbyJob("finni", POSTING_ID, 180_000, 230_000);

        service.fillMissingPay(List.of(job));

        assertThat(job.getPayMin()).isEqualTo(180_000);
        verify(client, never()).fetchPostings(anyString());
    }

    @Test
    void skipsJobsNotHostedOnAshby() {
        Job job = new Job(JobSource.HIREBASE, "1", "Acme", "Senior Engineer", null, true,
                null, null, null, "https://boards.greenhouse.io/acme/jobs/123", null);

        service.fillMissingPay(List.of(job));

        verify(client, never()).fetchPostings(anyString());
    }

    @Test
    void ignoresHourlyAndNonUsdSalaries() {
        when(client.fetchPostings("finni")).thenReturn(List.of(
                posting(POSTING_ID, salary("USD", "1 HOUR", 80.0, 100.0)),
                posting(OTHER_POSTING_ID, salary("CAD", "1 YEAR", 150_000.0, 200_000.0))));
        Job hourly = ashbyJob("finni", POSTING_ID, null, null);
        Job canadian = ashbyJob("finni", OTHER_POSTING_ID, null, null);

        service.fillMissingPay(List.of(hourly, canadian));

        assertThat(hourly.getPayMin()).isNull();
        assertThat(canadian.getPayMin()).isNull();
    }

    @Test
    void leavesPayMissingWhenAshbyHidesItOrPostingIsGone() {
        when(client.fetchPostings("finni")).thenReturn(List.of(posting(POSTING_ID, (AshbyJobBoard.Compensation) null)));
        Job hidden = ashbyJob("finni", POSTING_ID, null, null);
        Job gone = ashbyJob("finni", OTHER_POSTING_ID, null, null);

        service.fillMissingPay(List.of(hidden, gone));

        assertThat(hidden.getPayMin()).isNull();
        assertThat(gone.getPayMin()).isNull();
    }

    @Test
    void fetchesEachBoardOnce() {
        when(client.fetchPostings("finni")).thenReturn(List.of(
                posting(POSTING_ID, salary("USD", "1 YEAR", 140_000.0, 210_000.0)),
                posting(OTHER_POSTING_ID, salary("USD", "1 YEAR", 160_000.0, 220_000.0))));
        Job first = ashbyJob("finni", POSTING_ID, null, null);
        Job second = ashbyJob("finni", OTHER_POSTING_ID, null, null);

        service.fillMissingPay(List.of(first, second));

        verify(client).fetchPostings("finni");
        assertThat(first.getPayMax()).isEqualTo(210_000);
        assertThat(second.getPayMax()).isEqualTo(220_000);
    }

    private static Job ashbyJob(String boardSlug, String postingId, Integer payMin, Integer payMax) {
        return new Job(JobSource.HIREBASE, postingId, "Finni Health", "Senior Software Engineer", "Remote", true,
                payMin, payMax, null, "https://jobs.ashbyhq.com/" + boardSlug + "/" + postingId, null);
    }

    private static AshbyJobBoard.Posting posting(String id, AshbyJobBoard.SummaryComponent salary) {
        return posting(id, new AshbyJobBoard.Compensation(List.of(salary)));
    }

    private static AshbyJobBoard.Posting posting(String id, AshbyJobBoard.Compensation compensation) {
        return new AshbyJobBoard.Posting(id, null, null, null, null, null, null, null, null, null, compensation);
    }

    private static AshbyJobBoard.SummaryComponent salary(String currency, String interval, Double min, Double max) {
        return new AshbyJobBoard.SummaryComponent("Salary", interval, currency, min, max);
    }
}
