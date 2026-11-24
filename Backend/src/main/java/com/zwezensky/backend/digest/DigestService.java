package com.zwezensky.backend.digest;

import com.zwezensky.backend.job.Job;
import com.zwezensky.backend.job.JobRepository;
import com.zwezensky.backend.job.ScoringStatus;
import com.zwezensky.backend.settings.DigestSettings;
import com.zwezensky.backend.settings.SettingsService;
import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailPreparationException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;

@Service
public class DigestService {

    private final JobRepository jobRepository;
    private final DigestEmailFormatter formatter;
    private final JavaMailSender mailSender;
    private final SettingsService settingsService;
    private final String from;
    private final Clock clock;

    public DigestService(JobRepository jobRepository,
                         DigestEmailFormatter formatter,
                         JavaMailSender mailSender,
                         SettingsService settingsService,
                         @Value("${spring.mail.username}") String from,
                         Clock clock) {
        this.jobRepository = jobRepository;
        this.formatter = formatter;
        this.mailSender = mailSender;
        this.settingsService = settingsService;
        this.from = from;
        this.clock = clock;
    }

    /** Unsent jobs still inside the recency window, newest first: everything the digest could include. */
    public List<Job> findCandidates() {
        return jobRepository.findUnsentSince(clock.instant().minus(settingsService.loadFilterSettings().maxAge()));
    }

    /**
     * Emails the best candidates, then marks them sent. Sends a short "no new matches" email
     * when none qualify. If sending throws, the transaction rolls back and the jobs stay
     * unsent for the next run.
     *
     * @return how many jobs the email listed
     */
    @Transactional
    public int send() {
        if (from.isBlank()) {
            throw new IllegalStateException("Mail is not configured: set MAIL_USERNAME and MAIL_APP_PASSWORD in .env");
        }
        DigestSettings settings = settingsService.loadDigestSettings();
        String to = settings.to() == null ? from : settings.to();

        Instant now = clock.instant();
        List<Job> jobs = selectForDigest(findCandidates(), settings.maxJobs(), settings.minScore());
        DigestEmail email = formatter.format(jobs, now);

        mailSender.send(toMessage(email, to));
        jobs.forEach(job -> job.markSent(now));
        return jobs.size();
    }

    static List<Job> selectForDigest(List<Job> candidates, int maxJobs, int minScore) {
        Comparator<Job> scoredFirstThenHighestScore = Comparator
                .comparing((Job job) -> job.getScoringStatus() != ScoringStatus.SCORED)
                .thenComparing(job -> job.getScore() == null ? 0 : job.getScore(), Comparator.reverseOrder());
        return candidates.stream()
                .filter(job -> job.getExcludeReason() == null)
                .filter(job -> job.getScoringStatus() != ScoringStatus.SCORED || job.getScore() >= minScore)
                .sorted(scoredFirstThenHighestScore)
                .limit(maxJobs)
                .toList();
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
