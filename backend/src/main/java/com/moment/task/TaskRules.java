package com.moment.task;

import com.moment.config.OwnerProperties;
import org.springframework.stereotype.Component;
import org.springframework.beans.factory.annotation.Autowired;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.UUID;

@Component
public class TaskRules {
    private final ZoneId zoneId;
    private final Clock clock;

    @Autowired
    public TaskRules(OwnerProperties properties, Clock clock) {
        this(ZoneId.of(properties.getTimezone()), clock);
    }

    public TaskRules() {
        this(ZoneId.of("Asia/Shanghai"), Clock.systemUTC());
    }

    public TaskRules(ZoneId zoneId) {
        this(zoneId, Clock.systemUTC());
    }

    public TaskRules(ZoneId zoneId, Clock clock) {
        this.zoneId = zoneId;
        this.clock = clock;
    }

    public List<FieldError> validate(
            String title,
            TaskType type,
            Instant deadlineAt,
            Instant scheduledStartAt,
            Instant scheduledEndAt,
            Integer estimatedDurationMin
    ) {
        List<FieldError> errors = new ArrayList<>();
        Instant now = clock.instant();

        if (title == null || title.isBlank()) {
            errors.add(new FieldError("title", "任务名称不能为空"));
        } else if (title.trim().length() > 200) {
            errors.add(new FieldError("title", "任务名称不能超过 200 字"));
        }

        if (type == TaskType.ROAMING && deadlineAt != null) {
            errors.add(new FieldError("deadlineAt", "漫游任务不能设置截止时间"));
        }

        if (estimatedDurationMin != null
                && (estimatedDurationMin < 1 || estimatedDurationMin > 1440)) {
            errors.add(new FieldError("estimatedDurationMin", "预估耗时必须在 1 到 1440 分钟之间"));
        }

        boolean hasStart = scheduledStartAt != null;
        boolean hasEnd = scheduledEndAt != null;
        if (hasStart != hasEnd) {
            errors.add(new FieldError("scheduledStartAt", "执行时段必须同时设置开始和结束时间"));
            errors.add(new FieldError("scheduledEndAt", "执行时段必须同时设置开始和结束时间"));
        } else if (hasStart) {
            validateSchedule(scheduledStartAt, scheduledEndAt, now, errors);
        }

        return List.copyOf(errors);
    }

    private void validateSchedule(
            Instant start,
            Instant end,
            Instant now,
            List<FieldError> errors
    ) {
        if (!end.isAfter(start)) {
            errors.add(new FieldError("scheduledEndAt", "结束时间必须晚于开始时间"));
            return;
        }
        if (!end.atZone(zoneId).toLocalDate().equals(start.atZone(zoneId).toLocalDate())) {
            errors.add(new FieldError("scheduledEndAt", "执行时段不能跨午夜"));
            return;
        }
        if (!end.isAfter(now)) {
            errors.add(new FieldError("scheduledEndAt", "执行时段必须尚未结束"));
        }
    }

    public boolean overlaps(
            Instant candidateStart,
            Instant candidateEnd,
            Collection<Task> tasks,
            UUID excludedTaskId
    ) {
        return tasks.stream()
                .filter(Task::isPending)
                .filter(Task::hasExecutionBlock)
                .filter(task -> excludedTaskId == null || !task.getId().equals(excludedTaskId))
                .anyMatch(task ->
                        candidateStart.isBefore(task.getScheduledEndAt())
                                && candidateEnd.isAfter(task.getScheduledStartAt()));
    }
}
