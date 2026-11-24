package com.zwezensky.backend.digest;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.ZoneId;

@ConfigurationProperties("digest")
public record DigestProperties(ZoneId timeZone) {
}
