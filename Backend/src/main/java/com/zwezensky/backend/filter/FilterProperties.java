package com.zwezensky.backend.filter;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;
import java.util.List;

@ConfigurationProperties("filter")
public record FilterProperties(
        Duration maxAge,
        List<String> titleKeywords,
        List<String> excludedTitleWords,
        List<List<String>> requiredKeywordGroups,
        List<String> remoteCountries,
        List<String> localLocations,
        List<String> excludedLocations,
        int payFloor) {
}
