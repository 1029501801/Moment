package com.moment.scheduling;

import com.moment.task.Task;
import com.moment.task.TaskType;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;

@Component("momentTaskScheduler")
public class TaskScheduler {
    private static final Comparator<Task> AUTOMATIC_ORDER = Comparator
            .comparing(
                    Task::getDeadlineAt,
                    Comparator.nullsLast(Comparator.naturalOrder())
            )
            .thenComparing(Task::getCreatedAt)
            .thenComparing(Task::getId);

    public ScheduleDecision decide(Collection<Task> tasks, Instant now) {
        List<Task> pending = tasks.stream().filter(Task::isPending).toList();

        List<Task> activeBlocks = pending.stream()
                .filter(task -> task.hasActiveExecutionBlock(now))
                .sorted(Comparator
                        .comparing(Task::getScheduledStartAt, Comparator.nullsLast(Comparator.reverseOrder()))
                        .thenComparing(Task::getCreatedAt)
                        .thenComparing(Task::getId))
                .toList();

        if (!activeBlocks.isEmpty()) {
            return ScheduleDecision.locked(activeBlocks.getFirst());
        }

        return pending.stream()
                .filter(task -> task.getType() == TaskType.NORMAL)
                .min(AUTOMATIC_ORDER)
                .map(ScheduleDecision::normal)
                .orElseGet(ScheduleDecision::empty);
    }
}
