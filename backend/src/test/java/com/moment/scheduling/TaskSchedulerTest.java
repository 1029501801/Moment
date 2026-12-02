package com.moment.scheduling;

import com.moment.task.Task;
import com.moment.task.TaskStatus;
import com.moment.task.TaskType;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class TaskSchedulerTest {

    private final TaskScheduler scheduler = new TaskScheduler();
    private final Instant now = Instant.parse("2026-12-02T11:00:00Z");

    @Test
    void activeExecutionBlockWinsOverAnEarlierDeadline() {
        Task urgent = task("Urgent", TaskType.NORMAL, now.minusSeconds(3600));
        Task scheduled = task("Scheduled", TaskType.NORMAL, null,
                now.minusSeconds(600), now.plusSeconds(600));

        ScheduleDecision decision = scheduler.decide(List.of(urgent, scheduled), now);

        assertThat(decision.mode()).isEqualTo(ScheduleMode.LOCKED);
        assertThat(decision.currentTask()).contains(scheduled);
    }

    @Test
    void executionBlockEndIsExclusive() {
        Task task = task("Finished block", TaskType.NORMAL, null,
                now.minusSeconds(1800), now);

        ScheduleDecision decision = scheduler.decide(List.of(task), now);

        assertThat(decision.mode()).isEqualTo(ScheduleMode.NORMAL);
        assertThat(decision.currentTask()).contains(task);
    }

    @Test
    void normalTasksPreferNearestDeadline() {
        Task later = task("Later", TaskType.NORMAL, now.plusSeconds(7200));
        Task sooner = task("Sooner", TaskType.NORMAL, now.plusSeconds(1800));

        ScheduleDecision decision = scheduler.decide(List.of(later, sooner), now);

        assertThat(decision.currentTask()).contains(sooner);
    }

    @Test
    void overdueTaskRemainsEligible() {
        Task overdue = task("Overdue", TaskType.NORMAL, now.minusSeconds(3600));

        ScheduleDecision decision = scheduler.decide(List.of(overdue), now);

        assertThat(decision.mode()).isEqualTo(ScheduleMode.NORMAL);
        assertThat(decision.currentTask()).contains(overdue);
        assertThat(decision.currentTask().orElseThrow().isOverdueAt(now)).isTrue();
    }

    @Test
    void normalTasksWithoutDeadlineUseOldestCreationTime() {
        Task newer = taskAt("Newer", now.minusSeconds(60));
        Task older = taskAt("Older", now.minusSeconds(600));

        ScheduleDecision decision = scheduler.decide(List.of(newer, older), now);

        assertThat(decision.currentTask()).contains(older);
    }

    @Test
    void roamingTaskDoesNotEnterAutomaticHomeSelection() {
        Task roaming = task("Read a chapter", TaskType.ROAMING, null);

        ScheduleDecision decision = scheduler.decide(List.of(roaming), now);

        assertThat(decision.mode()).isEqualTo(ScheduleMode.EMPTY);
        assertThat(decision.currentTask()).isEmpty();
    }

    @Test
    void completedAndArchivedTasksAreExcluded() {
        Task completed = task("Completed", TaskType.NORMAL, now.minusSeconds(3600));
        completed.complete(now.minusSeconds(30));
        Task archived = task("Archived", TaskType.NORMAL, now.minusSeconds(7200));
        archived.archive(now.minusSeconds(20));

        ScheduleDecision decision = scheduler.decide(List.of(completed, archived), now);

        assertThat(decision.mode()).isEqualTo(ScheduleMode.EMPTY);
        assertThat(decision.currentTask()).isEmpty();
    }

    private Task task(String title, TaskType type, Instant deadline) {
        return task(title, type, deadline, null, null);
    }

    private Task task(
            String title,
            TaskType type,
            Instant deadline,
            Instant scheduledStart,
            Instant scheduledEnd
    ) {
        return Task.create(
                UUID.randomUUID(),
                "owner",
                title,
                type,
                deadline,
                scheduledStart,
                scheduledEnd,
                null,
                now.minusSeconds(3600)
        );
    }

    private Task taskAt(String title, Instant createdAt) {
        return Task.create(
                UUID.randomUUID(),
                "owner",
                title,
                TaskType.NORMAL,
                null,
                null,
                null,
                null,
                createdAt
        );
    }
}
