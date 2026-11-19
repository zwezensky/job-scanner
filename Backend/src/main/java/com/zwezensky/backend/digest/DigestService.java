package com.zwezensky.backend.digest;

import com.zwezensky.backend.filter.FilterProperties;
import com.zwezensky.backend.job.Job;
import com.zwezensky.backend.job.JobRepository;
import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Limit;
import org.springframework.mail.MailPreparationException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.List;

@Service
public class DigestService {

    private final JobRepository jobRepository;
    private final DigestEmailFormatter formatter;
    private final JavaMailSender mailSender;
    private final DigestProperties digestProperties;
    private final FilterProperties filterProperties;
    private final String from;
    private final Clock clock;

    public DigestService(JobRepository jobRepository,
                         DigestEmailFormatter formatter,
                         JavaMailSender mailSender,
                         DigestProperties digestProperties,
                         FilterProperties filterProperties,
                         @Value("${spring.mail.username}") String from,
                         Clock clock) {
        this.jobRepository = jobRepository;
        this.formatter = formatter;
        this.mailSender = mailSender;
        this.digestProperties = digestProperties;
        this.filterProperties = filterProperties;
        this.from = from;
        this.clock = clock;
    }

    /**
     * Emails the newest unsent jobs still inside the recency window, then marks them sent.
     * Sends a short "no new matches" email when there are none. If sending throws, the
     * transaction rolls back and the jobs stay unsent for the next run.
     *
     * @return how many jobs the email listed
     */
    @Transactional
    public int send() {
        if (from.isBlank()) {
            throw new IllegalStateException("Mail is not configured: set MAIL_USERNAME and MAIL_APP_PASSWORD in .env");
        }
        // Compose passes an unset DIGEST_TO as an empty string, so fall back here, not in properties.
        String to = digestProperties.to().isBlank() ? from : digestProperties.to();

        Instant now = clock.instant();
        List<Job> jobs = jobRepository.findUnsentSince(
                now.minus(filterProperties.maxAge()), Limit.of(digestProperties.maxJobs()));
        DigestEmail email = formatter.format(jobs, now);

        mailSender.send(toMessage(email, to));
        jobs.forEach(job -> job.markSent(now));
        return jobs.size();
    }

    private MimeMessage toMessage(DigestEmail email, String to) {
        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, "UTF-8");
            helper.setFrom(from);
            helper.setTo(to);
            helper.setSubject(email.subject());
            helper.setText(email.html(), true);
            return message;
        } catch (MessagingException e) {
            throw new MailPreparationException(e);
        }
    }
}
