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
     * Emails the best scored candidates, then marks them sent. Sends a short "no new matches"
     * email when none qualify. Unscored jobs stay unsent, so a later run can score them; the
     * email counts them so an API outage doesn't look like a quiet day. If sending throws,
     * the transaction rolls back and the jobs stay unsent for the next run.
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
        List<Job> candidates = findCandidates();
        List<Job> jobs = selectForDigest(candidates, settings.maxJobs(), settings.minScore());
        DigestEmail email = formatter.format(jobs, countUnscored(candidates), now);

        mailSender.send(toMessage(email, to));
        jobs.forEach(job -> job.markSent(now));
        return jobs.size();
    }

    // Only scored jobs are emailed: once sent, a job is never scored, so an unscored one would skip every check.
    static List<Job> selectForDigest(List<Job> candidates, int maxJobs, int minScore) {
        return candidates.stream()
                .filter(job -> job.getScoringStatus() == ScoringStatus.SCORED)
                .filter(job -> job.getExcludeReason() == null)
                .filter(job -> job.getScore() >= minScore)
                .sorted(Comparator.comparing(Job::getScore, Comparator.reverseOrder()))
                .limit(maxJobs)
                .toList();
    }

    static UnscoredJobCounts countUnscored(List<Job> candidates) {
        return new UnscoredJobCounts(
                countWithStatus(candidates, ScoringStatus.UNSCORED),
                countWithStatus(candidates, ScoringStatus.NEEDS_REVIEW));
    }

    private static long countWithStatus(List<Job> candidates, ScoringStatus status) {
        return candidates.stream().filter(job -> job.getScoringStatus() == status).count();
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
