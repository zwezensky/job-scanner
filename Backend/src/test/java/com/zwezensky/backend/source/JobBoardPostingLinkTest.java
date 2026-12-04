package com.zwezensky.backend.source;

import com.zwezensky.backend.watchlist.BoardType;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;

class JobBoardPostingLinkTest {

    private static final String POSTING_ID = "a1b2c3d4-0000-4000-8000-000000000001";

    @ParameterizedTest
    @ValueSource(strings = {
            "https://job-boards.greenhouse.io/tebra/jobs/4759623005",
            "https://boards.greenhouse.io/tebra/jobs/4759623005",
            "https://job-boards.eu.greenhouse.io/tebra/jobs/4759623005",
            "https://boards.eu.greenhouse.io/tebra/jobs/4759623005?gh_src=hirebase"})
    void readsGreenhouseLinks(String url) {
        assertThat(JobBoardPostingLink.parse(url))
                .contains(new JobBoardPostingLink(BoardType.GREENHOUSE, "tebra", "4759623005"));
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "https://jobs.lever.co/Flex/" + POSTING_ID,
            "https://jobs.eu.lever.co/Flex/" + POSTING_ID + "/apply"})
    void readsLeverLinksAndKeepsSlugCase(String url) {
        assertThat(JobBoardPostingLink.parse(url))
                .contains(new JobBoardPostingLink(BoardType.LEVER, "Flex", POSTING_ID));
    }

    @Test
    void readsAshbyLink() {
        assertThat(JobBoardPostingLink.parse("https://jobs.ashbyhq.com/finni/" + POSTING_ID))
                .contains(new JobBoardPostingLink(BoardType.ASHBY, "finni", POSTING_ID));
    }

    @Test
    void ignoresApplicationSuffixAndQuery() {
        assertThat(JobBoardPostingLink.parse("https://jobs.ashbyhq.com/finni/" + POSTING_ID + "/application?utm_source=hirebase"))
                .contains(new JobBoardPostingLink(BoardType.ASHBY, "finni", POSTING_ID));
    }

    @Test
    void decodesEncodedBoardSlug() {
        assertThat(JobBoardPostingLink.parse("https://jobs.ashbyhq.com/Forward%20Financing/" + POSTING_ID))
                .contains(new JobBoardPostingLink(BoardType.ASHBY, "Forward Financing", POSTING_ID));
    }

    @Test
    void matchesHostRegardlessOfCase() {
        assertThat(JobBoardPostingLink.parse("https://JOBS.LEVER.CO/spotify/" + POSTING_ID))
                .contains(new JobBoardPostingLink(BoardType.LEVER, "spotify", POSTING_ID));
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {
            "https://careers.airbnb.com/positions/123?gh_jid=123",
            "https://boards.greenhouse.io/embed/job_app?for=tebra&token=4759623005",
            "https://job-boards.greenhouse.io/tebra",
            "https://jobs.lever.co/spotify",
            "https://jobs.ashbyhq.com/finni",
            "https://jobs.ashbyhq.com/",
            "https://cvshealth.wd1.myworkdayjobs.com/CVS_Health_Careers/job/123",
            "not a url"})
    void rejectsLinksThatArentBoardPostings(String url) {
        assertThat(JobBoardPostingLink.parse(url)).isEmpty();
    }
}
