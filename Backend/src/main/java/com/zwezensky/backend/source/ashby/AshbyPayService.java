package com.zwezensky.backend.source.ashby;

import com.zwezensky.backend.job.Job;
import com.zwezensky.backend.source.JobBoardPostingLink;
import com.zwezensky.backend.source.PayRange;
import com.zwezensky.backend.watchlist.BoardType;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Discovery APIs often miss pay that the company's Ashby board publishes, so jobs linked to
 * jobs.ashbyhq.com with no pay get it from Ashby's free public API before the filters run.
 */
@Service
public class AshbyPayService {

    private static final Logger log = LoggerFactory.getLogger(AshbyPayService.class);

    private final AshbyClient client;

    public AshbyPayService(AshbyClient client) {
        this.client = client;
    }

    private record JobOnAshby(Job job, JobBoardPostingLink link) {
    }

    /** Fetches each board once, however many of its jobs need pay. Jobs Ashby has no annual USD pay for are left as they are. */
    public void fillMissingPay(List<Job> jobs) {
        Map<String, List<JobOnAshby>> jobsByBoard = jobs.stream()
                .filter(job -> job.getPayMin() == null && job.getPayMax() == null)
                .flatMap(job -> JobBoardPostingLink.parse(job.getUrl())
                        .filter(link -> link.boardType() == BoardType.ASHBY)
                        .map(link -> new JobOnAshby(job, link))
                        .stream())
                .collect(Collectors.groupingBy(jobOnAshby -> jobOnAshby.link().boardSlug()));

        if (jobsByBoard.isEmpty()) {
            return;
        }

        int filled = 0;
        for (Map.Entry<String, List<JobOnAshby>> board : jobsByBoard.entrySet()) {
            Map<String, AshbyJobBoard.Posting> postingsById = client.fetchPostings(board.getKey()).stream()
                    .filter(posting -> posting.id() != null)
                    .collect(Collectors.toMap(AshbyJobBoard.Posting::id, Function.identity(), (first, second) -> first));

            for (JobOnAshby jobOnAshby : board.getValue()) {
                Optional<PayRange> pay = Optional.ofNullable(postingsById.get(jobOnAshby.link().postingId()))
                        .flatMap(AshbyJobBoard.Posting::annualUsdSalary);
                if (pay.isPresent()) {
                    jobOnAshby.job().fillMissingPay(pay.get().min(), pay.get().max());
                    filled++;
                }
            }
        }
        int jobsNeedingPay = jobsByBoard.values().stream().mapToInt(List::size).sum();
        log.info("Ashby pay: filled {} of {} jobs from {} boards", filled, jobsNeedingPay, jobsByBoard.size());
    }
}
