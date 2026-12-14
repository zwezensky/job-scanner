package com.zwezensky.backend.job;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;

import java.util.List;

public record JobIdsDto(@NotEmpty @Size(max = 1000) List<Long> ids) {
}
