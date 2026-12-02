package com.moment.push;

import com.moment.task.Task;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.List;

@Service
public class ReminderService {
    private final DueTaskRepository taskRepository;
    private final PushGateway pushGateway;
    private final ReminderPolicy policy;
    private final Clock clock;

    public ReminderService(
            DueTaskRepository taskRepository,
            PushGateway pushGateway,
            ReminderPolicy policy,
            Clock clock
    ) {
        this.taskRepository = taskRepository;
        this.pushGateway = pushGateway;
        this.policy = policy;
        this.clock = clock;
    }

    @Transactional
    public void processDueReminders() {
        Instant now = clock.instant();
        List<Task> candidates = taskRepository.findDueCandidates(now.minusSeconds(120), now);
        for (Task task : candidates) {
            if (task.getStartNotifiedAt() != null
                    || !task.hasExecutionBlock()
                    || !policy.isDue(task.getScheduledStartAt(), now)) {
                continue;
            }
            boolean delivered = pushGateway.sendToOwner(
                    task.getOwnerId(),
                    task.getTitle(),
                    task.getId()
            );
            if (delivered) {
                task.setStartNotifiedAt(now);
                taskRepository.markNotified(task.getId(), now);
            }
        }
    }
}
