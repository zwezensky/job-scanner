package com.zwezensky.backend;

import com.zwezensky.backend.digest.DigestProperties;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;

@Component
public class BusinessDay {

    private final Clock clock;
    private final ZoneId zone;

    public BusinessDay(Clock clock, DigestProperties digestProperties) {
        this.clock = clock;
        this.zone = digestProperties.timeZone();
    }

    public Instant startOfToday() {
        return LocalDate.ofInstant(clock.instant(), zone).atStartOfDay(zone).toInstant();
    }

    public LocalTime timeNow() {
        return LocalTime.ofInstant(clock.instant(), zone);
    }
}
