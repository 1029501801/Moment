package com.moment.task;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.moment.roaming.RoamingSelector;
import com.moment.scheduling.ScheduleDecision;
import com.moment.scheduling.TaskScheduler;
import com.moment.sync.RevisionService;
import com.moment.user.AppUser;
import com.moment.web.ApiException;
import com.moment.web.TaskDtos.ActiveBlock;
import com.moment.web.TaskDtos.CreateTaskRequest;
import com.moment.web.TaskDtos.DashboardResponse;
import com.moment.web.TaskDtos.TaskResponse;
import com.moment.web.TaskDtos.UpdateTaskRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
public class TaskService {
    private final TaskMapper taskMapper;
    private final TaskRules rules;
    private final TaskScheduler scheduler;
    private final RoamingSelector roamingSelector;
    private final RevisionService revisions;
    private final Clock clock;

    public TaskService(
            TaskMapper taskMapper,
            TaskRules rules,
            TaskScheduler scheduler,
            RoamingSelector roamingSelector,
            RevisionService revisions,
            Clock clock
    ) {
        this.taskMapper = taskMapper;
        this.rules = rules;
        this.scheduler = scheduler;
        this.roamingSelector = roamingSelector;
        this.revisions = revisions;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public List<TaskResponse> list(AppUser owner, TaskStatus status) {
        LambdaQueryWrapper<Task> query = new LambdaQueryWrapper<Task>()
                .eq(Task::getOwnerId, owner.getId())
                .orderByDesc(Task::getCreatedAt);
        if (status != null) {
            query.eq(Task::getStatus, status);
        }
        Instant now = clock.instant();
        return taskMapper.selectList(query).stream()
                .map(task -> TaskResponse.from(task, now))
                .toList();
    }

    @Transactional
    public TaskResponse create(AppUser owner, CreateTaskRequest request) {
        Instant now = clock.instant();
        validate(request.title(), request.resolvedType(), request.deadlineAt(),
                request.scheduledStartAt(), request.scheduledEndAt(),
                request.estimatedDurationMin());
        checkOverlap(owner.getId(), request.scheduledStartAt(), request.scheduledEndAt(), null);

        Task task = Task.create(
                UUID.randomUUID(),
                owner.getId(),
                request.title(),
                request.resolvedType(),
                request.deadlineAt(),
                request.scheduledStartAt(),
                request.scheduledEndAt(),
                request.estimatedDurationMin(),
                now
        );
        taskMapper.insert(task);
        revisions.publish();
        return TaskResponse.from(task, now);
    }

    @Transactional
    public TaskResponse update(AppUser owner, UUID taskId, UpdateTaskRequest request) {
        Task task = requireTask(owner.getId(), taskId);
        assertVersion(task, request.version());
        validate(request.title(), request.resolvedType(), request.deadlineAt(),
                request.scheduledStartAt(), request.scheduledEndAt(),
                request.estimatedDurationMin());
        checkOverlap(owner.getId(), request.scheduledStartAt(), request.scheduledEndAt(), taskId);

        boolean scheduleChanged = !java.util.Objects.equals(
                task.getScheduledStartAt(), request.scheduledStartAt()
        );
        task.setTitle(request.title().trim());
        task.setType(request.resolvedType());
        task.setDeadlineAt(request.deadlineAt());
        task.setScheduledStartAt(request.scheduledStartAt());
        task.setScheduledEndAt(request.scheduledEndAt());
        task.setEstimatedDurationMin(request.estimatedDurationMin());
        task.setUpdatedAt(clock.instant());
        task.setVersion(task.getVersion() + 1);
        if (scheduleChanged) {
            task.setStartNotifiedAt(null);
        }
        persistWithVersion(owner.getId(), task);
        revisions.publish();
        return TaskResponse.from(task, clock.instant());
    }

    @Transactional
    public TaskResponse complete(AppUser owner, UUID taskId, long version) {
        Task task = requireVersionedTask(owner, taskId, version);
        task.complete(clock.instant());
        persistWithVersion(owner.getId(), task);
        revisions.publish();
        return TaskResponse.from(task, clock.instant());
    }

    @Transactional
    public TaskResponse archive(AppUser owner, UUID taskId, long version) {
        Task task = requireVersionedTask(owner, taskId, version);
        task.archive(clock.instant());
        persistWithVersion(owner.getId(), task);
        revisions.publish();
        return TaskResponse.from(task, clock.instant());
    }

    @Transactional
    public TaskResponse restore(AppUser owner, UUID taskId, long version) {
        Task task = requireVersionedTask(owner, taskId, version);
        task.restore(clock.instant());
        persistWithVersion(owner.getId(), task);
        revisions.publish();
        return TaskResponse.from(task, clock.instant());
    }

    @Transactional(readOnly = true)
    public TaskResponse get(AppUser owner, UUID taskId) {
        return TaskResponse.from(requireTask(owner.getId(), taskId), clock.instant());
    }

    @Transactional(readOnly = true)
    public DashboardResponse dashboard(AppUser owner) {
        Instant now = clock.instant();
        List<Task> tasks = allTasks(owner.getId());
        ScheduleDecision decision = scheduler.decide(tasks, now);
        TaskResponse current = decision.currentTask()
                .map(task -> TaskResponse.from(task, now))
                .orElse(null);
        ActiveBlock block = decision.currentTask()
                .filter(task -> "LOCKED".equals(decision.mode().name()))
                .map(task -> new ActiveBlock(
                        task.getId(),
                        task.getScheduledStartAt(),
                        task.getScheduledEndAt()
                ))
                .orElse(null);
        UUID previous = owner.getLastRoamingTaskId() == null
                ? null
                : UUID.fromString(owner.getLastRoamingTaskId());
        long roamingCount = roamingSelector.candidates(tasks, previous).size();

        return new DashboardResponse(
                now,
                decision.mode().name(),
                current,
                block,
                roamingCount,
                revisions.current()
        );
    }

    @Transactional(readOnly = true)
    public List<Task> allTasks(String ownerId) {
        return taskMapper.selectList(new LambdaQueryWrapper<Task>()
                .eq(Task::getOwnerId, ownerId));
    }

    private void validate(
            String title,
            TaskType type,
            Instant deadline,
            Instant start,
            Instant end,
            Integer duration
    ) {
        List<FieldError> errors = rules.validate(title, type, deadline, start, end, duration);
        if (!errors.isEmpty()) {
            throw new ApiException(
                    HttpStatus.UNPROCESSABLE_ENTITY,
                    "TASK_VALIDATION_FAILED",
                    "任务信息不符合规则",
                    errors
            );
        }
    }

    private void checkOverlap(String ownerId, Instant start, Instant end, UUID excludedId) {
        if (start == null || end == null) {
            return;
        }
        List<Task> pending = taskMapper.selectList(new LambdaQueryWrapper<Task>()
                .eq(Task::getOwnerId, ownerId)
                .eq(Task::getStatus, TaskStatus.PENDING));
        Task conflict = pending.stream()
                .filter(Task::hasExecutionBlock)
                .filter(task -> excludedId == null || !task.getId().equals(excludedId))
                .filter(task -> start.isBefore(task.getScheduledEndAt())
                        && end.isAfter(task.getScheduledStartAt()))
                .findFirst()
                .orElse(null);
        if (conflict != null) {
            throw new ApiException(
                    HttpStatus.CONFLICT,
                    "TASK_SCHEDULE_OVERLAP",
                    "执行时段与已有任务重叠",
                    java.util.Map.of(
                            "conflictTaskId", conflict.getId().toString(),
                            "conflictTaskTitle", conflict.getTitle()
                    )
            );
        }
    }

    private Task requireTask(String ownerId, UUID taskId) {
        Task task = taskMapper.selectOne(new LambdaQueryWrapper<Task>()
                .eq(Task::getId, taskId)
                .eq(Task::getOwnerId, ownerId));
        if (task == null) {
            throw new ApiException(HttpStatus.NOT_FOUND, "TASK_NOT_FOUND", "任务不存在");
        }
        return task;
    }

    private Task requireVersionedTask(AppUser owner, UUID taskId, long version) {
        Task task = requireTask(owner.getId(), taskId);
        assertVersion(task, version);
        return task;
    }

    private void assertVersion(Task task, long requestedVersion) {
        if (task.getVersion() != requestedVersion) {
            throw new ApiException(
                    HttpStatus.CONFLICT,
                    "TASK_VERSION_CONFLICT",
                    "任务已在其他设备发生变化，请刷新后重试"
            );
        }
    }

    private void persistWithVersion(String ownerId, Task task) {
        long previousVersion = task.getVersion() - 1;
        UpdateWrapper<Task> update = new UpdateWrapper<Task>()
                .eq("id", task.getId())
                .eq("owner_id", ownerId)
                .eq("version", previousVersion)
                .set("title", task.getTitle())
                .set("type", task.getType().name())
                .set("deadline_at", task.getDeadlineAt())
                .set("scheduled_start_at", task.getScheduledStartAt())
                .set("scheduled_end_at", task.getScheduledEndAt())
                .set("estimated_duration_min", task.getEstimatedDurationMin())
                .set("status", task.getStatus().name())
                .set("updated_at", task.getUpdatedAt())
                .set("completed_at", task.getCompletedAt())
                .set("start_notified_at", task.getStartNotifiedAt())
                .set("version", task.getVersion());
        if (taskMapper.update(null, update) != 1) {
            throw new ApiException(
                    HttpStatus.CONFLICT,
                    "TASK_VERSION_CONFLICT",
                    "任务已在其他设备发生变化，请刷新后重试"
            );
        }
    }
}
