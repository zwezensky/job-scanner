package com.zwezensky.backend.job;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;

/**
 * One job posting, normalized from whichever board it came from.
 *
 * This is a class and not a record because JPA needs a no-arg constructor
 * and non-final fields to build and populate entities.
 */
@Entity
@Table(name = "job")
public class Job {

    public static final int NOTES_MAX_LENGTH = 255;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    private JobSource source;

    @Column(name = "external_id", nullable = false, columnDefinition = "text")
    private String externalId;

    @Column(nullable = false, columnDefinition = "text")
    private String company;

    @Column(nullable = false, columnDefinition = "text")
    private String title;

    @Column(columnDefinition = "text")
    private String location;

    @Column(nullable = false)
    private boolean remote;

    @Column(name = "pay_min")
    private Integer payMin;

    @Column(name = "pay_max")
    private Integer payMax;

    @Column(name = "posted_at")
    private Instant postedAt;

    @Column(nullable = false, columnDefinition = "text")
    private String url;

    @Column(columnDefinition = "text")
    private String description;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "sent_at")
    private Instant sentAt;

    @Column(nullable = false)
    private boolean saved;

    @Column(nullable = false)
    private boolean seen;

    @Column(length = NOTES_MAX_LENGTH)
    private String notes;

    @Enumerated(EnumType.STRING)
    @Column(name = "application_status", length = 20)
    private ApplicationStatus applicationStatus;

    @Column(name = "applied_at")
    private Instant appliedAt;

    @Enumerated(EnumType.STRING)
    @Column(name = "scoring_status", nullable = false, length = 16)
    private ScoringStatus scoringStatus = ScoringStatus.UNSCORED;

    private Integer score;

    @Column(columnDefinition = "text")
    private String fit;

    @Column(columnDefinition = "text")
    private String watch;

    @Column(name = "exclude_reason", columnDefinition = "text")
    private String excludeReason;

    @Column(name = "scoring_failure", columnDefinition = "text")
    private String scoringFailure;

    @Column(name = "scored_at")
    private Instant scoredAt;

    @JdbcTypeCode(SqlTypes.JSON)
    private String assessment;

    protected Job() {
    }

    public Job(JobSource source,
               String externalId,
               String company,
               String title,
               String location,
               boolean remote,
               Integer payMin,
               Integer payMax,
               Instant postedAt,
               String url,
               String description) {
        this.source = source;
        this.externalId = externalId;
        this.company = company;
        this.title = title;
        this.location = location;
        this.remote = remote;
        this.payMin = payMin;
        this.payMax = payMax;
        this.postedAt = postedAt;
        this.url = url;
        this.description = description;
    }

    public Long getId() {
        return id;
    }

    public JobSource getSource() {
        return source;
    }

    public String getExternalId() {
        return externalId;
    }

    public String getCompany() {
        return company;
    }

    public String getTitle() {
        return title;
    }

    public String getLocation() {
        return location;
    }

    public boolean isRemote() {
        return remote;
    }

    public Integer getPayMin() {
        return payMin;
    }

    public Integer getPayMax() {
        return payMax;
    }

    public Instant getPostedAt() {
        return postedAt;
    }

    public String getUrl() {
        return url;
    }

    public String getDescription() {
        return description;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getSentAt() {
        return sentAt;
    }

    public void fillMissingPay(int payMin, int payMax) {
        if (this.payMin == null && this.payMax == null) {
            this.payMin = payMin;
            this.payMax = payMax;
        }
    }

    public void markSent(Instant sentAt) {
        this.sentAt = sentAt;
    }

    public boolean isSaved() {
        return saved;
    }

    public void setSaved(boolean saved) {
        this.saved = saved;
        if (saved) {
            seen = true;
        }
    }

    public boolean isSeen() {
        return seen;
    }

    public String getNotes() {
        return notes;
    }

    public void setNotes(String notes) {
        this.notes = notes;
        if (notes != null) {
            seen = true;
        }
    }

    public ApplicationStatus getApplicationStatus() {
        return applicationStatus;
    }

    public Instant getAppliedAt() {
        return appliedAt;
    }

    public void setApplicationStatus(ApplicationStatus applicationStatus, Instant now) {
        this.applicationStatus = applicationStatus;
        if (applicationStatus == null) {
            appliedAt = null;
            return;
        }
        seen = true;
        if (applicationStatus == ApplicationStatus.APPLIED && appliedAt == null) {
            appliedAt = now;
        }
    }

    public ScoringStatus getScoringStatus() {
        return scoringStatus;
    }

    public Integer getScore() {
        return score;
    }

    public String getFit() {
        return fit;
    }

    public String getWatch() {
        return watch;
    }

    public String getExcludeReason() {
        return excludeReason;
    }

    public String getScoringFailure() {
        return scoringFailure;
    }

    public Instant getScoredAt() {
        return scoredAt;
    }

    public String getAssessment() {
        return assessment;
    }

    public void markScored(int score, String assessment, String fit, String watch, String excludeReason, Instant scoredAt) {
        this.scoringStatus = ScoringStatus.SCORED;
        this.score = score;
        this.assessment = assessment;
        this.fit = fit;
        this.watch = watch;
        this.excludeReason = excludeReason;
        this.scoringFailure = null;
        this.scoredAt = scoredAt;
    }

    public void markNeedsReview(String scoringFailure, Instant scoredAt) {
        this.scoringStatus = ScoringStatus.NEEDS_REVIEW;
        this.scoringFailure = scoringFailure;
        this.scoredAt = scoredAt;
    }
}
