package com.zwezensky.backend.filter;

import java.util.List;
import java.util.Optional;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * Matches any of a list of words as whole words, case-insensitive, with an optional plural "s":
 * "manager" matches "Managers", "staff" doesn't match "Staffing", and "java" doesn't match
 * "JavaScript". An empty or missing list matches nothing.
 */
final class KeywordPattern {

    private final Optional<Pattern> pattern;

    private KeywordPattern(Optional<Pattern> pattern) {
        this.pattern = pattern;
    }

    static KeywordPattern anyWholeWord(List<String> words) {
        if (words == null) {
            return new KeywordPattern(Optional.empty());
        }
        String alternatives = words.stream()
                .map(String::strip)
                .filter(word -> !word.isEmpty())
                .map(Pattern::quote)
                .collect(Collectors.joining("|"));
        if (alternatives.isEmpty()) {
            return new KeywordPattern(Optional.empty());
        }
        // Lookarounds instead of \b, which needs a letter on one side and so never matches after "C#".
        return new KeywordPattern(Optional.of(
                Pattern.compile("(?<!\\w)(?:" + alternatives + ")s?(?!\\w)", Pattern.CASE_INSENSITIVE)));
    }

    boolean isEmpty() {
        return pattern.isEmpty();
    }

    boolean foundIn(String text) {
        return pattern.map(p -> p.matcher(text).find()).orElse(false);
    }

    String removeFrom(String text) {
        return pattern.map(p -> p.matcher(text).replaceAll("")).orElse(text);
    }
}
