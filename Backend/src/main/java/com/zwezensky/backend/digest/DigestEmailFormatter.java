package com.zwezensky.backend.digest;

import com.zwezensky.backend.job.Job;
import com.zwezensky.backend.job.PayRangeFormatter;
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

    public DigestEmail format(List<Job> jobs, UnscoredJobCounts unscored, Instant now) {
        String today = DATE.format(now.atZone(zone));
        if (jobs.isEmpty()) {
            String message = unscored.isEmpty()
                    ? "<p>No new matches today. The run finished normally.</p>"
                    : "<p>No scored matches today.</p>";
            return new DigestEmail("JobScanner " + today + ": no new matches", message + unscoredNote(unscored));
        }

        String subject = "JobScanner " + today + ": " + jobs.size() + (jobs.size() == 1 ? " new match" : " new matches");
        // One stacked block per job instead of a wide table, so it reads on a phone.
        // Styles are inline because many mail clients drop <style> tags.
        StringBuilder html = new StringBuilder(
                "<div style=\"max-width:600px;font-family:sans-serif;font-size:15px;line-height:1.4;color:#222\">\n");
        for (Job job : jobs) {
            html.append("<div style=\"padding:12px 0;border-bottom:1px solid #ddd\">")
                    .append("<div style=\"font-size:16px;font-weight:bold\"><a href=\"").append(htmlEscape(job.getUrl()))
                    .append("\">").append(htmlEscape(job.getTitle())).append("</a></div>")
                    .append("<div style=\"color:#555\">").append(htmlEscape(job.getCompany()))
                    .append(" · ").append(htmlEscape(orDash(job.getLocation()))).append("</div>")
                    .append("<div style=\"color:#555\"><b style=\"color:#222\">Score ").append(job.getScore()).append("</b>")
                    .append(" · ").append(PayRangeFormatter.format(job.getPayMin(), job.getPayMax()))
                    .append(" · Posted ").append(posted(job.getPostedAt())).append("</div>")
                    .append("<div style=\"margin-top:6px\"><b>Fit:</b> ").append(htmlEscape(job.getFit())).append("</div>")
                    .append("<div><b>Watch:</b> ").append(htmlEscape(job.getWatch())).append("</div>")
                    .append("</div>\n");
        }
        html.append(unscoredNote(unscored)).append("</div>");
        return new DigestEmail(subject, html.toString());
    }

    private static String unscoredNote(UnscoredJobCounts unscored) {
        StringBuilder note = new StringBuilder();
        if (unscored.waitingToBeScored() > 0) {
            note.append("<p style=\"color:#555\">").append(jobs(unscored.waitingToBeScored()))
                    .append(unscored.waitingToBeScored() == 1 ? " is" : " are")
                    .append(" waiting to be scored on a later run.</p>");
        }
        if (unscored.needsReview() > 0) {
            note.append("<p style=\"color:#555\">").append(jobs(unscored.needsReview()))
                    .append(" couldn't be scored and won't be emailed.</p>");
        }
        return note.toString();
    }

    private static String jobs(long count) {
        return count == 1 ? "1 job" : count + " jobs";
    }

    private String posted(Instant postedAt) {
        return postedAt == null ? "—" : DATE.format(postedAt.atZone(zone));
    }

    private static String orDash(String value) {
        return value == null ? "—" : value;
    }
}
