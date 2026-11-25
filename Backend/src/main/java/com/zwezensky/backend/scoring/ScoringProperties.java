package com.zwezensky.backend.scoring;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties("scoring")
public record ScoringProperties(String model, long maxTokens, String effort, int dailyJobCap) {
}
