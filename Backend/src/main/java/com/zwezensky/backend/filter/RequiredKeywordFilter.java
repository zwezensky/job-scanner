package com.zwezensky.backend.filter;

import com.zwezensky.backend.job.Job;
import com.zwezensky.backend.settings.FilterSettings;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

@Component
@Order(5)
public class RequiredKeywordFilter implements JobFilter {

    @Override
    public String name() {
        return "required keywords";
    }

    /**
     * Every group needs at least one of its words in the title or description: "java,c#" and
     * "react,angular" means (Java or C#) and (React or Angular). Runs last because it scans the
     * whole description. A job with no description passes, and no groups means no requirement.
     * Watchlist jobs skip this check: the companies were picked by hand, and their postings
     * sometimes name no language or tool at all, so Claude judges them instead.
     */
    @Override
    public boolean accepts(Job job, FilterSettings settings) {
        if (job.getSource().isWatchlistBoard() || job.getDescription() == null) {
            return true;
        }
        String text = job.getTitle() + "\n" + job.getDescription();
        return settings.requiredKeywordGroups().stream()
                .map(KeywordPattern::anyWholeWord)
                .filter(group -> !group.isEmpty())
                .allMatch(group -> group.foundIn(text));
    }
}
