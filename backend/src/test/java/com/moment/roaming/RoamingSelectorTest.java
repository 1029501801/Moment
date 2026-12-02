package com.moment.roaming;

import com.moment.task.Task;
import com.moment.task.TaskType;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class RoamingSelectorTest {
    private final RoamingSelector selector = new RoamingSelector();
    private final Instant now = Instant.parse("2026-12-02T11:00:00Z");

    @Test
    void onlyEligibleUnscheduledRoamingTasksAreCandidates() {
        Task eligible = roaming("Read");
        Task normal = normal("Study");
        Task scheduled = roamingScheduled("Practice");
        Task completed = roaming("Walk");
        completed.complete(now.minusSeconds(5));

        List<Task> candidates = selector.candidates(
                List.of(eligible, normal, scheduled, completed),
                null
        );

        assertThat(candidates).containsExactly(eligible);
    }

    @Test
    void previousTaskIsExcludedWhenAnotherCandidateExists() {
        Task previous = roaming("Read");
        Task other = roaming("Draw");

        List<Task> candidates = selector.candidates(List.of(previous, other), previous.getId());

        assertThat(candidates).containsExactly(other);
    }

    @Test
    void previousTaskRemainsWhenItIsTheOnlyCandidate() {
        Task previous = roaming("Read");

        List<Task> candidates = selector.candidates(List.of(previous), previous.getId());

        assertThat(candidates).containsExactly(previous);
    }

    private Task roaming(String title) {
        return Task.create(
                UUID.randomUUID(), "owner", title, TaskType.ROAMING,
                null, null, null, null, now.minusSeconds(120)
        );
    }

    private Task roamingScheduled(String title) {
        return Task.create(
                UUID.randomUUID(), "owner", title, TaskType.ROAMING,
                null, now.plusSeconds(600), now.plusSeconds(1200), null, now.minusSeconds(120)
        );
    }

    private Task normal(String title) {
        return Task.create(
                UUID.randomUUID(), "owner", title, TaskType.NORMAL,
                null, null, null, null, now.minusSeconds(120)
        );
    }
}
