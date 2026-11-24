package com.zwezensky.backend.settings;

import java.time.Duration;
import java.util.List;

public record FilterSettings(
        Duration maxAge,
        List<String> titleKeywords,
        List<String> excludedTitleWords,
        List<List<String>> requiredKeywordGroups,
        List<String> remoteCountries,
        List<String> localLocations,
        List<String> excludedLocations,
        int payFloor) {
}
