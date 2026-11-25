package com.zwezensky.backend.job;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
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
    public List<JobResultDto> listRecentJobs() {
        return jobResultsService.listRecentJobs();
    }
}
