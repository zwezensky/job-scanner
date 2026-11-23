package com.zwezensky.backend.job;

/**
 * The job board a posting came from. Stored in the database by name, so
 * renaming a constant needs a Liquibase changeset to update existing rows.
 */
public enum JobSource {
    GREENHOUSE,
    LEVER,
    HIREBASE
}
