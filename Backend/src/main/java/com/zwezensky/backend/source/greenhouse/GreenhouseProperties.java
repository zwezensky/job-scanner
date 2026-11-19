package com.zwezensky.backend.source.greenhouse;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.List;

/**
 * @param baseUrl    root of the public job board API, without a trailing slash
 * @param boardSlugs each company's board name, as in boards.greenhouse.io/{slug}
 */
@ConfigurationProperties("greenhouse")
public record GreenhouseProperties(String baseUrl, List<String> boardSlugs) {
}
