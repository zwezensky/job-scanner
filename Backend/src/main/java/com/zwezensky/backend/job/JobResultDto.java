package com.zwezensky.backend.job;

import java.time.Instant;

public record JobResultDto(
        long id,
        String company,
        String title,
        String location,
        boolean remote,
        String payRange,
        Instant postedAt,
        String url,
        ScoringStatus scoringStatus,
        Integer score,
        String fit,
        String watch,
        String excludeReason,
        boolean saved,
        boolean seen,
        String notes,
        ApplicationStatus applicationStatus,
        Instant appliedAt) {

    public static JobResultDto from(Job job) {
        return new JobResultDto(
                job.getId(),
                job.getCompany(),
                job.getTitle(),
                job.getLocation(),
                job.isRemote(),
                PayRangeFormatter.format(job.getPayMin(), job.getPayMax()),
                job.getPostedAt(),
                job.getUrl(),
                job.getScoringStatus(),
                job.getScore(),
                job.getFit(),
                job.getWatch(),
                job.getExcludeReason(),
                job.isSaved(),
                job.isSeen(),
                job.getNotes(),
                job.getApplicationStatus(),
                job.getAppliedAt());
    }
}
