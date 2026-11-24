package com.zwezensky.backend.filter;

import com.zwezensky.backend.job.Job;
import com.zwezensky.backend.settings.FilterSettings;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.regex.Pattern;

@Component
@Order(3)
public class LocationFilter implements JobFilter {

    private static final KeywordPattern REMOTE_WORD = KeywordPattern.anyWholeWord(List.of("remote"));
    private static final Pattern NON_LETTERS = Pattern.compile("\\P{L}");

    @Override
    public String name() {
        return "location";
    }

    /** A job with no location passes, and Claude judges it from the description. */
    @Override
    public boolean accepts(Job job, FilterSettings settings) {
        String location = job.getLocation();
        if (location == null) {
            return true;
        }
        if (KeywordPattern.anyWholeWord(settings.excludedLocations()).foundIn(location)) {
            return false;
        }
        if (KeywordPattern.anyWholeWord(settings.localLocations()).foundIn(location)) {
            return true;
        }
        KeywordPattern remoteCountries = KeywordPattern.anyWholeWord(settings.remoteCountries());
        if (job.isRemote() && remoteCountries.foundIn(location)) {
            return true;
        }
        return isOnlyRemoteOrCountry(location, remoteCountries);
    }

    // "Remote", "United States", and "Remote - USA" leave nothing once those words and punctuation are removed.
    // "Remote - Canada" and "San Francisco, United States" leave a place name, so they fail.
    private static boolean isOnlyRemoteOrCountry(String location, KeywordPattern remoteCountries) {
        String rest = remoteCountries.removeFrom(REMOTE_WORD.removeFrom(location));
        return NON_LETTERS.matcher(rest).replaceAll("").isEmpty();
    }
}
