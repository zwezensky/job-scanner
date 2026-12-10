package com.zwezensky.backend.job;

import jakarta.validation.constraints.Size;

public record JobNotesDto(@Size(max = Job.NOTES_MAX_LENGTH) String notes) {
}
