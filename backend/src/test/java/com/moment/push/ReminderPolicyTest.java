package com.moment.push;

import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;

class ReminderPolicyTest {
    private final ReminderPolicy policy = new ReminderPolicy();
    private final Instant start = Instant.parse("2026-12-02T11:00:00Z");

    @Test
    void reminderIsNotDueBeforeBlockStarts() {
        assertThat(policy.isDue(start, start.minusSeconds(1))).isFalse();
    }

    @Test
    void reminderIsDueAtStart() {
        assertThat(policy.isDue(start, start)).isTrue();
    }

    @Test
    void reminderRemainsDueForTwoMinutesAfterStart() {
        assertThat(policy.isDue(start, start.plusSeconds(120))).isTrue();
    }

    @Test
    void staleReminderIsNotSent() {
        assertThat(policy.isDue(start, start.plusSeconds(121))).isFalse();
    }
}
