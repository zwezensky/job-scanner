package com.zwezensky.backend.source;

import org.springframework.data.jpa.repository.JpaRepository;

public interface SourceCursorRepository extends JpaRepository<SourceCursor, String> {
}
