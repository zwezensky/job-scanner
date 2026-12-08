package com.zwezensky.backend.run;

import com.zwezensky.backend.BusinessDay;
import com.zwezensky.backend.digest.DigestService;
import com.zwezensky.backend.filter.JobFilterService;
import com.zwezensky.backend.job.IngestResult;
import com.zwezensky.backend.job.Job;
import com.zwezensky.backend.job.JobIngestService;
import com.zwezensky.backend.scoring.JobScoringService;
import com.zwezensky.backend.scoring.ScoringSummary;
import com.zwezensky.backend.source.FetchResult;
import com.zwezensky.backend.source.JobSourceFetcher;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Service
public class RunService {

    private static final Logger log = LoggerFactory.getLogger(RunService.class);

    // The day's digest goes out at the first scheduled check at or after this time.
    private static final LocalTime EARLIEST_RUN_TIME = LocalTime.of(8, 0);

    private final List<JobSourceFetcher> jobSourceFetchers;
    private final JobFilterService jobFilterService;
    private final JobIngestService jobIngestService;
    private final JobScoringService jobScoringService;
    private final DigestService digestService;
    private final PipelineRunRepository pipelineRunRepository;
    private final BusinessDay businessDay;
    private final Clock clock;

    public RunService(List<JobSourceFetcher> jobSourceFetchers,
                      JobFilterService jobFilterService,
                      JobIngestService jobIngestService,
                      JobScoringService jobScoringService,
                      DigestService digestService,
                      PipelineRunRepository pipelineRunRepository,
                      BusinessDay businessDay,
                      Clock clock) {
        this.jobSourceFetchers = jobSourceFetchers;
        this.jobFilterService = jobFilterService;
        this.jobIngestService = jobIngestService;
        this.jobScoringService = jobScoringService;
        this.digestService = digestService;
        this.pipelineRunRepository = pipelineRunRepository;
        this.businessDay = businessDay;
        this.clock = clock;
    }

    public Optional<PipelineRunDto> findLatestRun() {
        return pipelineRunRepository.findFirstByOrderByFinishedAtDesc().map(PipelineRunDto::from);
    }

    public synchronized void runIfNotDoneToday() {
        if (businessDay.timeNow().isBefore(EARLIEST_RUN_TIME)) {
            log.debug("Skipping scheduled run: before {}", EARLIEST_RUN_TIME);
            return;
        }
        if (pipelineRunRepository.existsByEmailSentTrueAndFinishedAtGreaterThanEqual(businessDay.startOfToday())) {
            log.debug("Skipping scheduled run: today's digest was already sent");
            return;
        }
        run(RunTrigger.SCHEDULED);
    }

    public synchronized RunResult run(RunTrigger trigger) {
        Instant startedAt = clock.instant();
        List<FetchResult> fetchResults = fetchFromAllSources();
        List<Job> jobs = fetchResults.stream().flatMap(fetchResult -> fetchResult.jobs().stream()).toList();

        List<Job> matched = jobFilterService.apply(jobs);
        matched.forEach(job -> log.info("Match: {} | {} | {}", job.getCompany(), job.getTitle(), job.getLocation()));

        IngestResult ingest = jobIngestService.ingest(matched);

        ScoringSummary scoring = jobScoringService.scoreJobs(digestService.findCandidates());

        boolean emailSent = false;
        int emailedJobs = 0;
        try {
            emailedJobs = digestService.send();
            emailSent = true;
        } catch (RuntimeException e) {
            log.error("Digest email failed; jobs stay unsent for the next run: {}", e.getMessage());
        }

        RunResult result = new RunResult(
                jobs.size(), matched.size(), ingest.saved(), ingest.skipped(), scoring, emailSent, emailedJobs,
                FetchResult.lowestQuotaRemaining(fetchResults));
        pipelineRunRepository.save(new PipelineRun(trigger, startedAt, clock.instant(), result));
        log.info("Run finished ({}): {}", trigger, result);
        return result;
    }

    private List<FetchResult> fetchFromAllSources() {
        List<FetchResult> fetchResults = new ArrayList<>();
        for (JobSourceFetcher fetcher : jobSourceFetchers) {
            String sourceName = fetcher.getClass().getSimpleName();
            try {
                FetchResult fetchResult = fetcher.fetchJobs();
                log.info("{}: fetched {} jobs", sourceName, fetchResult.jobs().size());
                fetchResults.add(fetchResult);
            } catch (RuntimeException e) {
                log.error("{}: fetch failed, skipping this source", sourceName, e);
            }
        }
        return fetchResults;
    }
}
