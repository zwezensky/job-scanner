package com.zwezensky.backend.job;

import org.springframework.data.jpa.repository.JpaRepository;

public interface JobRepository extends JpaRepository<Job, Long> {

    /** True when this posting is already stored, matching the table's unique key. */
    boolean existsBySourceAndExternalId(JobSource source, String externalId);
}
