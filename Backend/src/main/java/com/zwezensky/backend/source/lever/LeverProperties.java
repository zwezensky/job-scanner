package com.zwezensky.backend.source.lever;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.List;

/**
 * @param baseUrl      root of the public postings API, without a trailing slash
 * @param companySlugs each company's Lever name, as in jobs.lever.co/{slug}
 */
@ConfigurationProperties("lever")
public record LeverProperties(String baseUrl, List<String> companySlugs) {
}
