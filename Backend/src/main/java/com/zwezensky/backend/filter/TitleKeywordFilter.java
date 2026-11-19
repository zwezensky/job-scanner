package com.zwezensky.backend.filter;

import com.zwezensky.backend.job.Job;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

@Component
@Order(2)
public class TitleKeywordFilter implements JobFilter {

    private final Optional<Pattern> keywords;
    private final Optional<Pattern> excludedWords;

    public TitleKeywordFilter(FilterProperties properties) {
        this.keywords = wordPattern(properties.titleKeywords());
        this.excludedWords = wordPattern(properties.excludedTitleWords());
    }

    @Override
    public String name() {
        return "title";
    }

    /** An empty keyword list lets every title through; an empty excluded list excludes nothing. */
    @Override
    public boolean accepts(Job job) {
        String title = job.getTitle();
        if (title == null) {
            return false;
        }
        boolean hasKeyword = keywords.map(p -> p.matcher(title).find()).orElse(true);
        boolean hasExcluded = excludedWords.map(p -> p.matcher(title).find()).orElse(false);
        return hasKeyword && !hasExcluded;
    }

    // Whole words, case-insensitive, with an optional plural "s": "manager" matches
    // "Managers" but "staff" doesn't match "Staffing".
    private static Optional<Pattern> wordPattern(List<String> words) {
        if (words == null) {
            return Optional.empty();
        }
        String alternatives = words.stream()
                .map(String::strip)
                .filter(word -> !word.isEmpty())
                .map(Pattern::quote)
                .collect(Collectors.joining("|"));
        if (alternatives.isEmpty()) {
            return Optional.empty();
        }
        return Optional.of(Pattern.compile("\\b(?:" + alternatives + ")s?\\b", Pattern.CASE_INSENSITIVE));
    }
}
