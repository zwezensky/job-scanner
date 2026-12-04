package com.zwezensky.backend.scoring;

import com.zwezensky.backend.job.JobResultDto;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class ScoringController {

    private final JobScoringService jobScoringService;

    public ScoringController(JobScoringService jobScoringService) {
        this.jobScoringService = jobScoringService;
    }

    @PostMapping("/api/jobs/{id}/score")
    public JobResultDto rescoreJob(@PathVariable long id) {
        return JobResultDto.from(jobScoringService.rescoreJob(id));
    }
}
