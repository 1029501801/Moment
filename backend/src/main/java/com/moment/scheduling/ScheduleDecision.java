package com.moment.scheduling;

import com.moment.task.Task;

import java.util.Optional;

public record ScheduleDecision(ScheduleMode mode, Optional<Task> currentTask) {
    public static ScheduleDecision locked(Task task) {
        return new ScheduleDecision(ScheduleMode.LOCKED, Optional.of(task));
    }

    public static ScheduleDecision normal(Task task) {
        return new ScheduleDecision(ScheduleMode.NORMAL, Optional.of(task));
    }

    public static ScheduleDecision empty() {
        return new ScheduleDecision(ScheduleMode.EMPTY, Optional.empty());
    }
}
