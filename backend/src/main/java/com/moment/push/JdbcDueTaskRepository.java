package com.moment.push;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.moment.task.Task;
import com.moment.task.TaskMapper;
import com.moment.task.TaskStatus;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Repository
public class JdbcDueTaskRepository implements DueTaskRepository {
    private final TaskMapper taskMapper;

    public JdbcDueTaskRepository(TaskMapper taskMapper) {
        this.taskMapper = taskMapper;
    }

    @Override
    public List<Task> findDueCandidates(Instant from, Instant to) {
        return taskMapper.selectList(new LambdaQueryWrapper<Task>()
                .eq(Task::getStatus, TaskStatus.PENDING)
                .isNotNull(Task::getScheduledStartAt)
                .isNull(Task::getStartNotifiedAt)
                .between(Task::getScheduledStartAt, from, to));
    }

    @Override
    public void markNotified(UUID taskId, Instant notifiedAt) {
        taskMapper.update(null, new UpdateWrapper<Task>()
                .eq("id", taskId)
                .eq("status", TaskStatus.PENDING.name())
                .set("start_notified_at", notifiedAt));
    }
}
