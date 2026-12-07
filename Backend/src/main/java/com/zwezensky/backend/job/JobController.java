package com.zwezensky.backend.job;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/jobs")
public class JobController {

    private final JobResultsService jobResultsService;

    public JobController(JobResultsService jobResultsService) {
        this.jobResultsService = jobResultsService;
    }

    @GetMapping
    public List<JobResultDto> listRecentJobs(
            @RequestParam(defaultValue = "" + JobResultsService.DEFAULT_WINDOW_DAYS)
            @Min(1) @Max(JobResultsService.MAX_WINDOW_DAYS) int days) {
        return jobResultsService.listRecentJobs(days);
    }
}
