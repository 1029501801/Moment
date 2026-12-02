package com.moment.roaming;

import com.moment.task.Task;
import com.moment.task.TaskType;
import org.springframework.stereotype.Component;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

@Component
public class RoamingSelector {
    public List<Task> candidates(Collection<Task> tasks, UUID previousTaskId) {
        List<Task> eligible = tasks.stream()
                .filter(Task::isPending)
                .filter(task -> task.getType() == TaskType.ROAMING)
                .filter(task -> !task.hasExecutionBlock())
                .toList();

        if (eligible.size() <= 1 || previousTaskId == null) {
            return eligible;
        }

        List<Task> withoutPrevious = eligible.stream()
                .filter(task -> !task.getId().equals(previousTaskId))
                .toList();
        return withoutPrevious.isEmpty() ? eligible : withoutPrevious;
    }
}
