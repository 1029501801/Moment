package com.moment.roaming;

import com.moment.task.Task;
import com.moment.user.AppUser;
import com.moment.user.UserService;
import com.moment.web.TaskDtos.TaskResponse;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

@Service
public class RoamingService {
    private final com.moment.task.TaskService taskService;
    private final RoamingSelector selector;
    private final UserService userService;
    private final Clock clock;

    public RoamingService(
            com.moment.task.TaskService taskService,
            RoamingSelector selector,
            UserService userService,
            Clock clock
    ) {
        this.taskService = taskService;
        this.selector = selector;
        this.userService = userService;
        this.clock = clock;
    }

    @Transactional
    public TaskResponse draw(AppUser owner) {
        List<Task> tasks = taskService.allTasks(owner.getId());
        UUID previous = owner.getLastRoamingTaskId() == null
                ? null
                : UUID.fromString(owner.getLastRoamingTaskId());
        List<Task> candidates = selector.candidates(tasks, previous);
        if (candidates.isEmpty()) {
            return null;
        }
        Task selected = candidates.get(ThreadLocalRandom.current().nextInt(candidates.size()));
        userService.rememberRoamingTask(owner, selected.getId());
        return TaskResponse.from(selected, clock.instant());
    }
}
