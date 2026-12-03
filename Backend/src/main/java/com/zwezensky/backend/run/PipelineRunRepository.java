package com.zwezensky.backend.run;

import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;
import java.util.Optional;

public interface PipelineRunRepository extends JpaRepository<PipelineRun, Long> {

    boolean existsByEmailSentTrueAndFinishedAtGreaterThanEqual(Instant since);

    Optional<PipelineRun> findFirstByOrderByFinishedAtDesc();
}
