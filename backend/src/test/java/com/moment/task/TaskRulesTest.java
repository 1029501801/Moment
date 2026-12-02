package com.moment.task;

import com.moment.config.OwnerProperties;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class TaskRulesTest {
    private final Instant now = Instant.parse("2026-12-02T11:00:00Z");
    private final TaskRules rules = new TaskRules(
            ZoneId.of("Asia/Shanghai"),
            Clock.fixed(now, ZoneId.of("Asia/Shanghai"))
    );

    @Test
    void rejectsExecutionBlockThatCrossesMidnight() {
        List<FieldError> errors = rules.validate(
                "Study",
                TaskType.NORMAL,
                null,
                Instant.parse("2026-12-02T15:30:00Z"),
                Instant.parse("2026-12-02T16:30:00Z"),
                null
        );

        assertThat(errors).extracting(FieldError::field).contains("scheduledEndAt");
        assertThat(errors).extracting(FieldError::message).contains("执行时段不能跨午夜");
    }

    @Test
    void rejectsRoamingTaskWithDeadline() {
        List<FieldError> errors = rules.validate(
                "Read",
                TaskType.ROAMING,
                now.plusSeconds(3600),
                null,
                null,
                null
        );

        assertThat(errors).extracting(FieldError::field).contains("deadlineAt");
    }

    @Test
    void acceptsTitleOnlyNormalTask() {
        List<FieldError> errors = rules.validate(
                "Write diary",
                TaskType.NORMAL,
                null,
                null,
                null,
                null
        );

        assertThat(errors).isEmpty();
    }

    @Test
    void rejectsPartialOrPastExecutionBlock() {
        List<FieldError> errors = rules.validate(
                "Study",
                TaskType.NORMAL,
                null,
                now.minusSeconds(7200),
                now.minusSeconds(3600),
                null
        );

        assertThat(errors).extracting(FieldError::field).contains("scheduledEndAt");
    }

    @Test
    void detectsOverlapWithOtherPendingTaskOnly() {
        Task pending = scheduledTask(now.plusSeconds(600), now.plusSeconds(4200));
        Task completed = scheduledTask(now.plusSeconds(600), now.plusSeconds(4200));
        completed.complete(now.minusSeconds(10));

        boolean overlapsPending = rules.overlaps(
                now.plusSeconds(3600),
                now.plusSeconds(7200),
                List.of(pending, completed),
                null
        );

        assertThat(overlapsPending).isTrue();
        assertThat(rules.overlaps(
                now.plusSeconds(3600),
                now.plusSeconds(7200),
                List.of(completed),
                null
        )).isFalse();
    }

    @Test
    void excludesEditedTaskWhenCheckingItsOwnOverlap() {
        Task existing = scheduledTask(now.plusSeconds(600), now.plusSeconds(4200));

        boolean overlaps = rules.overlaps(
                existing.getScheduledStartAt(),
                existing.getScheduledEndAt(),
                List.of(existing),
                existing.getId()
        );

        assertThat(overlaps).isFalse();
    }

    @Test
    void usesConfiguredOwnerTimeZoneForMidnightValidation() {
        OwnerProperties properties = new OwnerProperties();
        properties.setTimezone("America/New_York");
        TaskRules configuredRules = new TaskRules(
                properties,
                Clock.fixed(now, ZoneId.of("America/New_York"))
        );

        List<FieldError> errors = configuredRules.validate(
                "Late work",
                TaskType.NORMAL,
                null,
                Instant.parse("2026-07-02T03:30:00Z"),
                Instant.parse("2026-07-02T04:30:00Z"),
                null
        );

        assertThat(errors).extracting(FieldError::message).contains("执行时段不能跨午夜");
    }

    private Task scheduledTask(Instant start, Instant end) {
        return Task.create(
                UUID.randomUUID(),
                "owner",
                "Task",
                TaskType.NORMAL,
                null,
                start,
                end,
                null,
                now.minusSeconds(3600)
        );
    }
}
