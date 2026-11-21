package com.zwezensky.backend.run;

import com.zwezensky.backend.BusinessDay;
import com.zwezensky.backend.digest.DigestService;
import com.zwezensky.backend.filter.JobFilterService;
import com.zwezensky.backend.job.IngestResult;
import com.zwezensky.backend.job.Job;
import com.zwezensky.backend.job.JobIngestService;
import com.zwezensky.backend.job.JobSource;
import com.zwezensky.backend.scoring.JobScoringService;
import com.zwezensky.backend.scoring.ScoringSummary;
import com.zwezensky.backend.source.greenhouse.GreenhouseClient;
import com.zwezensky.backend.source.greenhouse.GreenhouseNormalizer;
import com.zwezensky.backend.source.greenhouse.GreenhouseProperties;
import com.zwezensky.backend.source.greenhouse.GreenhouseResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Service
public class RunService {

    private static final Logger log = LoggerFactory.getLogger(RunService.class);

    private final GreenhouseProperties greenhouseProperties;
    private final GreenhouseClient greenhouseClient;
    private final GreenhouseNormalizer greenhouseNormalizer;
    private final JobFilterService jobFilterService;
    private final JobIngestService jobIngestService;
    private final JobScoringService jobScoringService;
    private final DigestService digestService;
    private final PipelineRunRepository pipelineRunRepository;
    private final BusinessDay businessDay;
    private final Clock clock;

    public RunService(GreenhouseProperties greenhouseProperties,
                      GreenhouseClient greenhouseClient,
                      GreenhouseNormalizer greenhouseNormalizer,
                      JobFilterService jobFilterService,
                      JobIngestService jobIngestService,
                      JobScoringService jobScoringService,
                      DigestService digestService,
                      PipelineRunRepository pipelineRunRepository,
                      BusinessDay businessDay,
                      Clock clock) {
        this.greenhouseProperties = greenhouseProperties;
        this.greenhouseClient = greenhouseClient;
        this.greenhouseNormalizer = greenhouseNormalizer;
        this.jobFilterService = jobFilterService;
        this.jobIngestService = jobIngestService;
        this.jobScoringService = jobScoringService;
        this.digestService = digestService;
        this.pipelineRunRepository = pipelineRunRepository;
        this.businessDay = businessDay;
        this.clock = clock;
    }

    /**
     * Runs the pipeline unless a digest already went out today, so frequent scheduled
     * checks still send at most one email a day. A run whose email failed doesn't count.
     */
    public synchronized void runIfNotDoneToday() {
        if (pipelineRunRepository.existsByEmailSentTrueAndFinishedAtGreaterThanEqual(businessDay.startOfToday())) {
            log.info("Skipping scheduled run: today's digest was already sent");
            return;
        }
        run(RunTrigger.SCHEDULED);
    }

    /**
     * Only jobs that pass the filters are stored. Synchronized so a manual run and
     * the scheduled run can't overlap and email the same jobs twice.
     */
    public synchronized RunResult run(RunTrigger trigger) {
        Instant startedAt = clock.instant();
        int fetched = 0;
        List<Job> jobs = new ArrayList<>();
        for (String boardSlug : greenhouseProperties.boardSlugs()) {
            List<GreenhouseResponse.Posting> postings = greenhouseClient.fetchJobs(boardSlug);
            fetched += postings.size();
            postings.stream()
                    .map(posting -> greenhouseNormalizer.normalize(posting, boardSlug))
                    .flatMap(Optional::stream)
                    .forEach(jobs::add);
        }

        List<Job> matched = jobFilterService.apply(jobs);
        matched.forEach(job -> log.info("Match: {} | {} | {}", job.getCompany(), job.getTitle(), job.getLocation()));

        IngestResult ingest = jobIngestService.ingest(JobSource.GREENHOUSE, matched);

        ScoringSummary scoring = jobScoringService.scoreJobs(digestService.findCandidates());

        // The saved jobs are already committed, so a mail failure only delays them to the next run.
        boolean emailSent = false;
        int emailedJobs = 0;
        try {
            emailedJobs = digestService.send();
            emailSent = true;
        } catch (RuntimeException e) {
            log.error("Digest email failed; jobs stay unsent for the next run: {}", e.getMessage());
        }

        RunResult result = new RunResult(
                fetched, matched.size(), ingest.saved(), ingest.skipped(), scoring, emailSent, emailedJobs);
        pipelineRunRepository.save(new PipelineRun(trigger, startedAt, clock.instant(), result));
        log.info("Run finished ({}): {}", trigger, result);
        return result;
    }
}
