package com.zwezensky.backend.digest;

import com.zwezensky.backend.job.Job;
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
                <th>Company</th><th>Title</th><th>Location</th><th>Pay</th><th>Posted</th></tr>
                """);
        for (Job job : jobs) {
            html.append("<tr style=\"border-bottom:1px solid #eee\">")
                    .append(cell(htmlEscape(job.getCompany())))
                    .append(cell("<a href=\"" + htmlEscape(job.getUrl()) + "\">" + htmlEscape(job.getTitle()) + "</a>"))
                    .append(cell(htmlEscape(orDash(job.getLocation()))))
                    .append(cell(pay(job.getPayMin(), job.getPayMax())))
                    .append(cell(posted(job.getPostedAt())))
                    .append("</tr>\n");
        }
        html.append("</table>");
        return new DigestEmail(subject, html.toString());
    }

    private String posted(Instant postedAt) {
        return postedAt == null ? "—" : DATE.format(postedAt.atZone(zone));
    }

    static String pay(Integer min, Integer max) {
        if (min == null && max == null) {
            return "Not listed";
        }
        if (min == null || max == null || min.equals(max)) {
            return thousands(min != null ? min : max);
        }
        return thousands(min) + "–" + thousands(max);
    }

    private static String thousands(int dollars) {
        return "$" + Math.round(dollars / 1000.0) + "k";
    }

    private static String orDash(String value) {
        return value == null ? "—" : value;
    }

    private static String cell(String content) {
        return "<td>" + content + "</td>";
    }
}
