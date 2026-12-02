package com.zwezensky.backend.source.ashby;

import com.zwezensky.backend.job.Job;
import com.zwezensky.backend.source.PayRange;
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

    private record JobOnAshby(Job job, AshbyPostingLink link) {
    }

    /** Fetches each board once, however many of its jobs need pay. Jobs Ashby has no annual USD pay for are left as they are. */
    public void fillMissingPay(List<Job> jobs) {
        Map<String, List<JobOnAshby>> jobsByBoard = jobs.stream()
                .filter(job -> job.getPayMin() == null && job.getPayMax() == null)
                .flatMap(job -> AshbyPostingLink.parse(job.getUrl())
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
                        .flatMap(AshbyPayService::annualUsdSalary);
                if (pay.isPresent()) {
                    jobOnAshby.job().fillMissingPay(pay.get().min(), pay.get().max());
                    filled++;
                }
            }
        }
        int jobsNeedingPay = jobsByBoard.values().stream().mapToInt(List::size).sum();
        log.info("Ashby pay: filled {} of {} jobs from {} boards", filled, jobsNeedingPay, jobsByBoard.size());
    }

    static Optional<PayRange> annualUsdSalary(AshbyJobBoard.Posting posting) {
        if (posting.compensation() == null || posting.compensation().summaryComponents() == null) {
            return Optional.empty();
        }
        return posting.compensation().summaryComponents().stream()
                .filter(component -> "Salary".equals(component.compensationType())
                        && "USD".equals(component.currencyCode())
                        && "1 YEAR".equals(component.interval())
                        && component.minValue() != null
                        && component.maxValue() != null)
                .findFirst()
                .map(salary -> new PayRange((int) Math.round(salary.minValue()), (int) Math.round(salary.maxValue())));
    }
}
