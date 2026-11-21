package com.zwezensky.backend.digest;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.ZoneId;

@ConfigurationProperties("digest")
public record DigestProperties(String to, int maxJobs, int minScore, ZoneId timeZone) {
}
