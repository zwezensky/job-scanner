package com.zwezensky.backend.filter;

import com.zwezensky.backend.job.Job;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

@Component
@Order(2)
public class TitleKeywordFilter implements JobFilter {

    private final KeywordPattern keywords;
    private final KeywordPattern excludedWords;

    public TitleKeywordFilter(FilterProperties properties) {
        this.keywords = KeywordPattern.anyWholeWord(properties.titleKeywords());
        this.excludedWords = KeywordPattern.anyWholeWord(properties.excludedTitleWords());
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
        boolean hasKeyword = keywords.isEmpty() || keywords.foundIn(title);
        return hasKeyword && !excludedWords.foundIn(title);
    }
}
