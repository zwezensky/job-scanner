package com.zwezensky.backend.run;

import java.time.Instant;

public record PipelineRunDto(
        Instant finishedAt,
        RunTrigger triggeredBy,
        boolean emailSent,
        int emailedJobs,
        Integer hirebaseQuotaRemaining) {

    static PipelineRunDto from(PipelineRun run) {
        return new PipelineRunDto(
                run.getFinishedAt(),
                run.getTriggeredBy(),
                run.isEmailSent(),
                run.getEmailedJobs(),
                run.getHirebaseQuotaRemaining());
    }
}
