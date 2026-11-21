package com.zwezensky.backend.digest;

import com.zwezensky.backend.job.Job;
import com.zwezensky.backend.job.PayRangeFormatter;
import com.zwezensky.backend.job.ScoringStatus;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;

import static org.springframework.web.util.HtmlUtils.htmlEscape;

@Component
public class DigestEmailFormatter {

    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("MMM d", Locale.US);

    private final ZoneId zone;

    public DigestEmailFormatter(DigestProperties properties) {
        this.zone = properties.timeZone();
    }

    public DigestEmail format(List<Job> jobs, Instant now) {
        String today = DATE.format(now.atZone(zone));
        if (jobs.isEmpty()) {
            return new DigestEmail(
                    "JobScanner " + today + ": no new matches",
                    "<p>No new matches today. The run finished normally.</p>");
        }

        String subject = "JobScanner " + today + ": " + jobs.size() + (jobs.size() == 1 ? " new match" : " new matches");
        StringBuilder html = new StringBuilder("""
                <table cellpadding="6" style="border-collapse:collapse;font-family:sans-serif;font-size:14px">
                <tr style="text-align:left;border-bottom:1px solid #ccc">\
                <th>Score</th><th>Company</th><th>Title</th><th>Location</th><th>Pay</th><th>Posted</th></tr>
                """);
        for (Job job : jobs) {
            boolean scored = job.getScoringStatus() == ScoringStatus.SCORED;
            html.append(scored ? "<tr>" : "<tr style=\"border-bottom:1px solid #eee\">")
                    .append(cell(scoreLabel(job)))
                    .append(cell(htmlEscape(job.getCompany())))
                    .append(cell("<a href=\"" + htmlEscape(job.getUrl()) + "\">" + htmlEscape(job.getTitle()) + "</a>"))
                    .append(cell(htmlEscape(orDash(job.getLocation()))))
                    .append(cell(PayRangeFormatter.format(job.getPayMin(), job.getPayMax())))
                    .append(cell(posted(job.getPostedAt())))
                    .append("</tr>\n");
            if (scored) {
                html.append("<tr style=\"border-bottom:1px solid #eee\"><td></td><td colspan=\"5\">")
                        .append("<b>Fit:</b> ").append(htmlEscape(job.getFit())).append("<br>")
                        .append("<b>Watch:</b> ").append(htmlEscape(job.getWatch()))
                        .append("</td></tr>\n");
            }
        }
        html.append("</table>");
        return new DigestEmail(subject, html.toString());
    }

    private static String scoreLabel(Job job) {
        return switch (job.getScoringStatus()) {
            case SCORED -> "<b>" + job.getScore() + "</b>";
            case NEEDS_REVIEW -> "Needs review";
            case UNSCORED -> "Unscored";
        };
    }

    private String posted(Instant postedAt) {
        return postedAt == null ? "—" : DATE.format(postedAt.atZone(zone));
    }

    private static String orDash(String value) {
        return value == null ? "—" : value;
    }

    private static String cell(String content) {
        return "<td>" + content + "</td>";
    }
}
