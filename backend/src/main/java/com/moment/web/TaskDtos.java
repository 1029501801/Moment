package com.moment.web;

import com.moment.task.Task;
import com.moment.task.TaskStatus;
import com.moment.task.TaskType;

import java.time.Instant;
import java.util.UUID;

public final class TaskDtos {
    private TaskDtos() {
    }

    public record CreateTaskRequest(
            String title,
            TaskType type,
            Instant deadlineAt,
            Instant scheduledStartAt,
            Instant scheduledEndAt,
            Integer estimatedDurationMin
    ) {
        public TaskType resolvedType() {
            return type == null ? TaskType.NORMAL : type;
        }
    }

    public record UpdateTaskRequest(
            String title,
            TaskType type,
            Instant deadlineAt,
            Instant scheduledStartAt,
            Instant scheduledEndAt,
            Integer estimatedDurationMin,
            long version
    ) {
        public TaskType resolvedType() {
            return type == null ? TaskType.NORMAL : type;
        }
    }

    public record TaskResponse(
            UUID id,
            String title,
            TaskType type,
            Instant deadlineAt,
            Instant scheduledStartAt,
            Instant scheduledEndAt,
            Integer estimatedDurationMin,
            TaskStatus status,
            Instant createdAt,
            Instant updatedAt,
            Instant completedAt,
            boolean overdue,
            long version
    ) {
        public static TaskResponse from(Task task, Instant now) {
            return new TaskResponse(
                    task.getId(),
                    task.getTitle(),
                    task.getType(),
                    task.getDeadlineAt(),
                    task.getScheduledStartAt(),
                    task.getScheduledEndAt(),
                    task.getEstimatedDurationMin(),
                    task.getStatus(),
                    task.getCreatedAt(),
                    task.getUpdatedAt(),
                    task.getCompletedAt(),
                    task.isOverdueAt(now),
                    task.getVersion()
            );
        }
    }

    public record ActiveBlock(
            UUID taskId,
            Instant startsAt,
            Instant endsAt
    ) {
    }

    public record DashboardResponse(
            Instant serverTime,
            String mode,
            TaskResponse currentTask,
            ActiveBlock activeBlock,
            long roamingCandidateCount,
            long revision
    ) {
    }
}
