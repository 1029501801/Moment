package com.moment.push;

import com.moment.task.Task;
import com.moment.task.TaskMapper;
import com.moment.task.TaskStatus;
import com.moment.task.TaskType;
import com.moment.web.TaskDtos.TaskResponse;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class ReminderServiceTest {
    @Test
    void completedTaskIsNotSentEvenWhenItsStartIsDue() {
        Instant start = Instant.parse("2026-12-02T11:00:00Z");
        Task task = Task.create(
                UUID.randomUUID(), "owner", "Study", TaskType.NORMAL,
                null, start, start.plusSeconds(3600), null, start.minusSeconds(3600)
        );
        task.complete(start.plusSeconds(1));

        FakeDueTaskRepository taskRepository = new FakeDueTaskRepository(List.of(task));
        FakePushGateway gateway = new FakePushGateway(true);
        ReminderService service = new ReminderService(
                taskRepository,
                gateway,
                new ReminderPolicy(),
                Clock.fixed(start.plusSeconds(30), ZoneOffset.UTC)
        );

        service.processDueReminders();

        assertThat(gateway.sentTitles).isEmpty();
    }

    @Test
    void dueTaskIsSentOnceAndMarked() {
        Instant start = Instant.parse("2026-12-02T11:00:00Z");
        Task task = Task.create(
                UUID.randomUUID(), "owner", "Study", TaskType.NORMAL,
                null, start, start.plusSeconds(3600), null, start.minusSeconds(3600)
        );

        FakeDueTaskRepository taskRepository = new FakeDueTaskRepository(List.of(task));
        FakePushGateway gateway = new FakePushGateway(true);
        ReminderService service = new ReminderService(
                taskRepository,
                gateway,
                new ReminderPolicy(),
                Clock.fixed(start.plusSeconds(10), ZoneOffset.UTC)
        );

        service.processDueReminders();
        service.processDueReminders();

        assertThat(gateway.sentTitles).containsExactly("Study");
        assertThat(task.getStartNotifiedAt()).isEqualTo(start.plusSeconds(10));
    }

    private static class FakePushGateway implements PushGateway {
        private final boolean succeeds;
        private final java.util.ArrayList<String> sentTitles = new java.util.ArrayList<>();

        private FakePushGateway(boolean succeeds) {
            this.succeeds = succeeds;
        }

        @Override
        public boolean sendToOwner(String ownerId, String title, UUID taskId) {
            sentTitles.add(title);
            return succeeds;
        }
    }

    private static class FakeDueTaskRepository implements DueTaskRepository {
        private final List<Task> tasks;

        private FakeDueTaskRepository(List<Task> tasks) {
            this.tasks = tasks;
        }

        @Override
        public List<Task> findDueCandidates(Instant from, Instant to) {
            return tasks.stream().filter(Task::isPending).toList();
        }

        @Override
        public void markNotified(UUID taskId, Instant notifiedAt) {
            tasks.stream()
                    .filter(task -> task.getId().equals(taskId))
                    .findFirst()
                    .ifPresent(task -> task.setStartNotifiedAt(notifiedAt));
        }
    }
}
