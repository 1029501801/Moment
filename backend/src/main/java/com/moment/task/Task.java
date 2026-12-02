package com.moment.task;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

@TableName(value = "moment_task", autoResultMap = true)
public class Task {
    @TableId(type = IdType.INPUT)
    private UUID id;
    private String ownerId;
    private String title;
    private TaskType type;
    private Instant deadlineAt;
    private Instant scheduledStartAt;
    private Instant scheduledEndAt;
    private Integer estimatedDurationMin;
    private TaskStatus status;
    private Instant createdAt;
    private Instant updatedAt;
    private Instant completedAt;
    private Instant startNotifiedAt;
    private long version;

    protected Task() {
    }

    public static Task create(
            UUID id,
            String ownerId,
            String title,
            TaskType type,
            Instant deadlineAt,
            Instant scheduledStartAt,
            Instant scheduledEndAt,
            Integer estimatedDurationMin,
            Instant createdAt
    ) {
        Task task = new Task();
        task.id = Objects.requireNonNull(id);
        task.ownerId = Objects.requireNonNull(ownerId);
        task.title = Objects.requireNonNull(title).trim();
        task.type = Objects.requireNonNull(type);
        task.deadlineAt = deadlineAt;
        task.scheduledStartAt = scheduledStartAt;
        task.scheduledEndAt = scheduledEndAt;
        task.estimatedDurationMin = estimatedDurationMin;
        task.status = TaskStatus.PENDING;
        task.createdAt = Objects.requireNonNull(createdAt);
        task.updatedAt = createdAt;
        task.completedAt = null;
        task.version = 0;
        return task;
    }

    public boolean isPending() {
        return status == TaskStatus.PENDING;
    }

    public boolean hasExecutionBlock() {
        return scheduledStartAt != null && scheduledEndAt != null;
    }

    public boolean hasActiveExecutionBlock(Instant at) {
        return isPending()
                && hasExecutionBlock()
                && !at.isBefore(scheduledStartAt)
                && at.isBefore(scheduledEndAt);
    }

    public boolean isOverdueAt(Instant at) {
        return isPending() && deadlineAt != null && at.isAfter(deadlineAt);
    }

    public void complete(Instant at) {
        status = TaskStatus.COMPLETED;
        completedAt = at;
        updatedAt = at;
        version++;
    }

    public void archive(Instant at) {
        status = TaskStatus.ARCHIVED;
        updatedAt = at;
        version++;
    }

    public void restore(Instant at) {
        status = TaskStatus.PENDING;
        completedAt = null;
        updatedAt = at;
        version++;
    }

    public UUID getId() {
        return id;
    }

    public String getOwnerId() {
        return ownerId;
    }

    public String getTitle() {
        return title;
    }

    public TaskType getType() {
        return type;
    }

    public Instant getDeadlineAt() {
        return deadlineAt;
    }

    public Instant getScheduledStartAt() {
        return scheduledStartAt;
    }

    public Instant getScheduledEndAt() {
        return scheduledEndAt;
    }

    public Integer getEstimatedDurationMin() {
        return estimatedDurationMin;
    }

    public TaskStatus getStatus() {
        return status;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public Instant getCompletedAt() {
        return completedAt;
    }

    public Instant getStartNotifiedAt() {
        return startNotifiedAt;
    }

    public long getVersion() {
        return version;
    }

    public void setOwnerId(String ownerId) {
        this.ownerId = ownerId;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public void setType(TaskType type) {
        this.type = type;
    }

    public void setDeadlineAt(Instant deadlineAt) {
        this.deadlineAt = deadlineAt;
    }

    public void setScheduledStartAt(Instant scheduledStartAt) {
        this.scheduledStartAt = scheduledStartAt;
    }

    public void setScheduledEndAt(Instant scheduledEndAt) {
        this.scheduledEndAt = scheduledEndAt;
    }

    public void setEstimatedDurationMin(Integer estimatedDurationMin) {
        this.estimatedDurationMin = estimatedDurationMin;
    }

    public void setStatus(TaskStatus status) {
        this.status = status;
    }

    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }

    public void setUpdatedAt(Instant updatedAt) {
        this.updatedAt = updatedAt;
    }

    public void setCompletedAt(Instant completedAt) {
        this.completedAt = completedAt;
    }

    public void setStartNotifiedAt(Instant startNotifiedAt) {
        this.startNotifiedAt = startNotifiedAt;
    }

    public void setVersion(long version) {
        this.version = version;
    }
}
