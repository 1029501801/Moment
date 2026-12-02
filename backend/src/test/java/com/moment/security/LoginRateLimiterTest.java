package com.moment.security;

import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

import static org.assertj.core.api.Assertions.assertThat;

class LoginRateLimiterTest {
    private final Instant now = Instant.parse("2026-12-02T11:00:00Z");
    private final Clock clock = Clock.fixed(now, ZoneOffset.UTC);
    private final LoginRateLimiter limiter = new LoginRateLimiter(clock, 3, 900);

    @Test
    void blocksSourceAfterConfiguredNumberOfFailures() {
        limiter.recordFailure("127.0.0.1");
        limiter.recordFailure("127.0.0.1");
        limiter.recordFailure("127.0.0.1");

        assertThat(limiter.isBlocked("127.0.0.1")).isTrue();
        assertThat(limiter.isBlocked("127.0.0.2")).isFalse();
    }

    @Test
    void successfulLoginClearsFailures() {
        limiter.recordFailure("127.0.0.1");
        limiter.clear("127.0.0.1");

        assertThat(limiter.isBlocked("127.0.0.1")).isFalse();
    }

    @Test
    void blockExpiresAfterWindow() {
        LoginRateLimiter shortWindow = new LoginRateLimiter(
                Clock.fixed(now.plusSeconds(901), ZoneOffset.UTC),
                3,
                900
        );
        limiter.recordFailure("127.0.0.1");
        limiter.recordFailure("127.0.0.1");
        limiter.recordFailure("127.0.0.1");

        assertThat(shortWindow.isBlocked("127.0.0.1")).isFalse();
    }
}
