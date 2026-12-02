package com.moment.push;

import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.Instant;

@Component
public class ReminderPolicy {
    private static final Duration GRACE_PERIOD = Duration.ofMinutes(2);

    public boolean isDue(Instant blockStart, Instant now) {
        return !now.isBefore(blockStart) && !now.isAfter(blockStart.plus(GRACE_PERIOD));
    }
}
