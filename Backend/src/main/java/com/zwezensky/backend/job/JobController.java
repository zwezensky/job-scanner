package com.zwezensky.backend.job;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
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

    @GetMapping("/saved")
    public List<JobResultDto> listSavedJobs() {
        return jobResultsService.listSavedJobs();
    }

    @GetMapping("/unseen")
    public List<JobResultDto> listUnseenJobs() {
        return jobResultsService.listUnseenJobs();
    }

    @GetMapping(path = "/{id}/description", produces = MediaType.TEXT_PLAIN_VALUE)
    public ResponseEntity<String> getDescription(@PathVariable long id) {
        return jobResultsService.loadDescription(id)
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.noContent().build());
    }

    @PutMapping("/seen")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void markSeen(@Valid @RequestBody JobIdsDto body) {
        jobResultsService.markSeen(body.ids());
    }

    @PutMapping("/{id}/saved")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void saveJob(@PathVariable long id) {
        jobResultsService.setSaved(id, true);
    }

    @DeleteMapping("/{id}/saved")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void unsaveJob(@PathVariable long id) {
        jobResultsService.setSaved(id, false);
    }

    @PutMapping("/{id}/notes")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void setNotes(@PathVariable long id, @Valid @RequestBody JobNotesDto body) {
        jobResultsService.setNotes(id, body.notes());
    }

    @PutMapping("/{id}/application-status")
    public JobResultDto setApplicationStatus(@PathVariable long id, @RequestBody JobApplicationStatusDto body) {
        return jobResultsService.setApplicationStatus(id, body.status());
    }
}
