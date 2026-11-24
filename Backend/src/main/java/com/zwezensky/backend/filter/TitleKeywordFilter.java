package com.zwezensky.backend.filter;

import com.zwezensky.backend.job.Job;
import com.zwezensky.backend.settings.FilterSettings;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

@Component
@Order(2)
public class TitleKeywordFilter implements JobFilter {

    @Override
    public String name() {
        return "title";
    }

    /** An empty keyword list lets every title through; an empty excluded list excludes nothing. */
    @Override
    public boolean accepts(Job job, FilterSettings settings) {
        String title = job.getTitle();
        if (title == null) {
            return false;
        }
        KeywordPattern keywords = KeywordPattern.anyWholeWord(settings.titleKeywords());
        boolean hasKeyword = keywords.isEmpty() || keywords.foundIn(title);
        return hasKeyword && !KeywordPattern.anyWholeWord(settings.excludedTitleWords()).foundIn(title);
    }
}
