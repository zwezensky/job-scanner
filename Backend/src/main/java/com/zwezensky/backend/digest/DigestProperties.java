package com.zwezensky.backend.digest;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.ZoneId;

/**
 * @param to       recipient address
 * @param maxJobs  how many jobs one email lists at most
 * @param timeZone used for dates in the email and for the run schedule
 */
@ConfigurationProperties("digest")
public record DigestProperties(String to, int maxJobs, ZoneId timeZone) {
}
