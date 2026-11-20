package com.zwezensky.backend.job;

import org.springframework.data.domain.Limit;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.time.Instant;
import java.util.List;
import java.util.Set;

public interface JobRepository extends JpaRepository<Job, Long> {

    boolean existsBySourceAndExternalId(JobSource source, String externalId);

    @Query("select j.externalId from Job j where j.source = :source")
    Set<String> findExternalIdsBySource(JobSource source);

    /** Jobs without a posted date count from when we first saw them. */
    @Query("""
            select j from Job j
            where j.sentAt is null and coalesce(j.postedAt, j.createdAt) >= :since
            order by coalesce(j.postedAt, j.createdAt) desc
            """)
    List<Job> findUnsentSince(Instant since, Limit limit);

    long countByScoredAtGreaterThanEqual(Instant since);
}
