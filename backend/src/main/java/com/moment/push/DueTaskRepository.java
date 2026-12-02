package com.moment.push;

import com.moment.task.Task;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public interface DueTaskRepository {
    List<Task> findDueCandidates(Instant from, Instant to);

    void markNotified(UUID taskId, Instant notifiedAt);
}
