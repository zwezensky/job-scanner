package com.zwezensky.backend.source.lever;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties("lever")
public record LeverProperties(String baseUrl) {
}
