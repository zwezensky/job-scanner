package com.zwezensky.backend.source.ashby;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties("ashby")
public record AshbyProperties(String baseUrl) {
}
