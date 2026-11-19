package com.zwezensky.backend.run;

import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;

public interface PipelineRunRepository extends JpaRepository<PipelineRun, Long> {

    boolean existsByEmailSentTrueAndFinishedAtGreaterThanEqual(Instant since);
}
