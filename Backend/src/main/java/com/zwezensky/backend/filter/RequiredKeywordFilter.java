package com.zwezensky.backend.filter;

import com.zwezensky.backend.job.Job;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
@Order(5)
public class RequiredKeywordFilter implements JobFilter {

    private final List<KeywordPattern> requiredGroups;

    public RequiredKeywordFilter(FilterProperties properties) {
        List<List<String>> groups = properties.requiredKeywordGroups();
        this.requiredGroups = groups == null ? List.of() : groups.stream()
                .map(KeywordPattern::anyWholeWord)
                .filter(group -> !group.isEmpty())
                .toList();
    }

    @Override
    public String name() {
        return "required keywords";
    }

    /**
     * Every group needs at least one of its words in the title or description: "java,c#" and
     * "react,angular" means (Java or C#) and (React or Angular). Runs last because it scans the
     * whole description. A job with no description passes, and no groups means no requirement.
     */
    @Override
    public boolean accepts(Job job) {
        if (job.getDescription() == null) {
            return true;
        }
        String text = job.getTitle() + "\n" + job.getDescription();
        return requiredGroups.stream().allMatch(group -> group.foundIn(text));
    }
}
