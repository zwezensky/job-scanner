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

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    private JobSource source;

    @Column(name = "external_id", nullable = false)
    private String externalId;

    @Column(nullable = false)
    private String company;

    @Column(nullable = false, length = 500)
    private String title;

    private String location;

    @Column(nullable = false)
    private boolean remote;

    @Column(name = "pay_min")
    private Integer payMin;

    @Column(name = "pay_max")
    private Integer payMax;

    @Column(name = "posted_at")
    private Instant postedAt;

    @Column(nullable = false, length = 2000)
    private String url;

    @Column(columnDefinition = "text")
    private String description;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "sent_at")
    private Instant sentAt;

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

    public void markSent(Instant sentAt) {
        this.sentAt = sentAt;
    }
}
