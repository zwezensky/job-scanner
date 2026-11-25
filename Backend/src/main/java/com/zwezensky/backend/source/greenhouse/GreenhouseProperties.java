package com.zwezensky.backend.source.greenhouse;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties("greenhouse")
public record GreenhouseProperties(String baseUrl) {
}
