package com.zwezensky.backend.run;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;

@Entity
@Table(name = "pipeline_run")
public class PipelineRun {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(name = "triggered_by", nullable = false, length = 16)
    private RunTrigger triggeredBy;

    @Column(name = "started_at", nullable = false)
    private Instant startedAt;

    @Column(name = "finished_at", nullable = false)
    private Instant finishedAt;

    @Column(nullable = false)
    private int fetched;

    @Column(nullable = false)
    private int matched;

    @Column(nullable = false)
    private int saved;

    @Column(nullable = false)
    private int skipped;

    @Column(name = "jobs_scored", nullable = false)
    private int jobsScored;

    @Column(name = "jobs_needing_review", nullable = false)
    private int jobsNeedingReview;

    @Column(name = "jobs_left_unscored", nullable = false)
    private int jobsLeftUnscored;

    @Column(name = "email_sent", nullable = false)
    private boolean emailSent;

    @Column(name = "emailed_jobs", nullable = false)
    private int emailedJobs;

    @Column(name = "hirebase_quota_remaining")
    private Integer hirebaseQuotaRemaining;

    protected PipelineRun() {
    }

    public PipelineRun(RunTrigger triggeredBy, Instant startedAt, Instant finishedAt, RunResult result) {
        this.triggeredBy = triggeredBy;
        this.startedAt = startedAt;
        this.finishedAt = finishedAt;
        this.fetched = result.fetched();
        this.matched = result.matched();
        this.saved = result.saved();
        this.skipped = result.skipped();
        this.jobsScored = result.scoring().scored();
        this.jobsNeedingReview = result.scoring().needsReview();
        this.jobsLeftUnscored = result.scoring().leftUnscored();
        this.emailSent = result.emailSent();
        this.emailedJobs = result.emailedJobs();
        this.hirebaseQuotaRemaining = result.hirebaseQuotaRemaining();
    }

    public RunTrigger getTriggeredBy() {
        return triggeredBy;
    }

    public Instant getFinishedAt() {
        return finishedAt;
    }

    public boolean isEmailSent() {
        return emailSent;
    }

    public int getEmailedJobs() {
        return emailedJobs;
    }

    public Integer getHirebaseQuotaRemaining() {
        return hirebaseQuotaRemaining;
    }
}
