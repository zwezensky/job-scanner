package com.zwezensky.backend.source.ashby;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class AshbyPostingLinkTest {

    private static final String POSTING_ID = "a1b2c3d4-0000-4000-8000-000000000001";

    @Test
    void readsBoardAndPostingFromLink() {
        assertThat(AshbyPostingLink.parse("https://jobs.ashbyhq.com/finni/" + POSTING_ID))
                .contains(new AshbyPostingLink("finni", POSTING_ID));
    }

    @Test
    void ignoresApplicationSuffixAndQuery() {
        assertThat(AshbyPostingLink.parse("https://jobs.ashbyhq.com/finni/" + POSTING_ID + "/application?utm_source=hirebase"))
                .contains(new AshbyPostingLink("finni", POSTING_ID));
    }

    @Test
    void decodesEncodedBoardSlug() {
        assertThat(AshbyPostingLink.parse("https://jobs.ashbyhq.com/Forward%20Financing/" + POSTING_ID))
                .contains(new AshbyPostingLink("Forward Financing", POSTING_ID));
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {
            "https://boards.greenhouse.io/acme/jobs/123",
            "https://jobs.ashbyhq.com/finni",
            "https://jobs.ashbyhq.com/",
            "not a url"})
    void rejectsLinksThatArentAshbyPostings(String url) {
        assertThat(AshbyPostingLink.parse(url)).isEmpty();
    }
}
