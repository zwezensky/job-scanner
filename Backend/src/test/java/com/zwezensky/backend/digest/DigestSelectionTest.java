package com.zwezensky.backend.digest;

import com.zwezensky.backend.job.Job;
import com.zwezensky.backend.job.JobSource;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class DigestSelectionTest {

    private static final Instant NOW = Instant.parse("2026-11-20T18:00:00Z");

    @Test
    void sendsOnlyScoredJobsRankedByScore() {
        List<Job> candidates = List.of(
                unscored("unscored"),
                scored("scored-61", 61),
                needsReview("needs-review"),
                scored("scored-88", 88));

        List<Job> selected = DigestService.selectForDigest(candidates, 5, 50);

        assertThat(selected).extracting(Job::getTitle).containsExactly("scored-88", "scored-61");
    }

    @Test
    void countsUnscoredAndNeedsReviewJobsButNotScoredOnes() {
        List<Job> candidates = List.of(
                unscored("a"), unscored("b"), needsReview("c"), scored("d", 30), scored("e", 90));

        assertThat(DigestService.countUnscored(candidates)).isEqualTo(new UnscoredJobCounts(2, 1));
    }

    @Test
    void leavesOutExcludedJobsEvenWithHighScores() {
        Job excluded = job("excluded-95");
        excluded.markScored(95, "{}", "f", "w", "On-site in NYC", NOW);

        List<Job> selected = DigestService.selectForDigest(List.of(excluded, scored("scored-70", 70)), 5, 50);

        assertThat(selected).extracting(Job::getTitle).containsExactly("scored-70");
    }

    @Test
    void leavesOutScoredJobsBelowMinimumButKeepsTheMinimumItself() {
        List<Job> candidates = List.of(scored("scored-49", 49), scored("scored-50", 50));

        List<Job> selected = DigestService.selectForDigest(candidates, 5, 50);

        assertThat(selected).extracting(Job::getTitle).containsExactly("scored-50");
    }

    @Test
    void keepsOnlyTheTopMaxJobs() {
        List<Job> candidates = List.of(scored("a", 60), scored("b", 90), scored("c", 75), scored("d", 80));

        List<Job> selected = DigestService.selectForDigest(candidates, 2, 50);

        assertThat(selected).extracting(Job::getTitle).containsExactly("b", "d");
    }

    private static Job scored(String title, int score) {
        Job job = job(title);
        job.markScored(score, "{}", "fit", "watch", null, NOW);
        return job;
    }

    private static Job needsReview(String title) {
        Job job = job(title);
        job.markNeedsReview("bad reply", NOW);
        return job;
    }

    private static Job unscored(String title) {
        return job(title);
    }

    private static Job job(String title) {
        return new Job(JobSource.GREENHOUSE, title, "Acme", title, "Remote", true,
                null, null, null, "https://example.com/" + title, null);
    }
}
