package com.zwezensky.backend.filter;

import com.zwezensky.backend.job.Job;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.regex.Pattern;

@Component
@Order(3)
public class LocationFilter implements JobFilter {

    private static final KeywordPattern REMOTE_WORD = KeywordPattern.anyWholeWord(List.of("remote"));
    private static final Pattern NON_LETTERS = Pattern.compile("\\P{L}");

    private final KeywordPattern remoteCountries;
    private final KeywordPattern localLocations;
    private final KeywordPattern excludedLocations;

    public LocationFilter(FilterProperties properties) {
        this.remoteCountries = KeywordPattern.anyWholeWord(properties.remoteCountries());
        this.localLocations = KeywordPattern.anyWholeWord(properties.localLocations());
        this.excludedLocations = KeywordPattern.anyWholeWord(properties.excludedLocations());
    }

    @Override
    public String name() {
        return "location";
    }

    /** A job with no location passes, and Claude judges it from the description. */
    @Override
    public boolean accepts(Job job) {
        String location = job.getLocation();
        if (location == null) {
            return true;
        }
        if (excludedLocations.foundIn(location)) {
            return false;
        }
        if (localLocations.foundIn(location)) {
            return true;
        }
        if (job.isRemote() && remoteCountries.foundIn(location)) {
            return true;
        }
        return isOnlyRemoteOrCountry(location);
    }

    // "Remote", "United States", and "Remote - USA" leave nothing once those words and punctuation are removed.
    // "Remote - Canada" and "San Francisco, United States" leave a place name, so they fail.
    private boolean isOnlyRemoteOrCountry(String location) {
        String rest = remoteCountries.removeFrom(REMOTE_WORD.removeFrom(location));
        return NON_LETTERS.matcher(rest).replaceAll("").isEmpty();
    }
}
