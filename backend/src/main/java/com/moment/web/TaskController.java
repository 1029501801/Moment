package com.moment.web;

import com.moment.roaming.RoamingService;
import com.moment.task.TaskService;
import com.moment.task.TaskStatus;
import com.moment.user.AppUser;
import com.moment.user.UserService;
import com.moment.web.TaskDtos.CreateTaskRequest;
import com.moment.web.TaskDtos.DashboardResponse;
import com.moment.web.TaskDtos.TaskResponse;
import com.moment.web.TaskDtos.UpdateTaskRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api")
public class TaskController {
    private final TaskService taskService;
    private final RoamingService roamingService;
    private final UserService userService;

    public TaskController(
            TaskService taskService,
            RoamingService roamingService,
            UserService userService
    ) {
        this.taskService = taskService;
        this.roamingService = roamingService;
        this.userService = userService;
    }

    @GetMapping("/dashboard")
    DashboardResponse dashboard(Authentication authentication) {
        return taskService.dashboard(userService.requireOwner(authentication));
    }

    @GetMapping("/tasks")
    List<TaskResponse> tasks(
            Authentication authentication,
            @RequestParam(required = false) TaskStatus status
    ) {
        return taskService.list(userService.requireOwner(authentication), status);
    }

    @GetMapping("/tasks/{id}")
    TaskResponse task(Authentication authentication, @PathVariable UUID id) {
        return taskService.get(userService.requireOwner(authentication), id);
    }

    @PostMapping("/tasks")
    @ResponseStatus(HttpStatus.CREATED)
    TaskResponse create(
            Authentication authentication,
            @RequestBody CreateTaskRequest request
    ) {
        return taskService.create(userService.requireOwner(authentication), request);
    }

    @PutMapping("/tasks/{id}")
    TaskResponse update(
            Authentication authentication,
            @PathVariable UUID id,
            @RequestBody UpdateTaskRequest request
    ) {
        return taskService.update(userService.requireOwner(authentication), id, request);
    }

    @PostMapping("/tasks/{id}/complete")
    TaskResponse complete(
            Authentication authentication,
            @PathVariable UUID id,
            @RequestHeader("If-Match") String version
    ) {
        return taskService.complete(
                userService.requireOwner(authentication),
                id,
                parseVersion(version)
        );
    }

    @PostMapping("/tasks/{id}/archive")
    TaskResponse archive(
            Authentication authentication,
            @PathVariable UUID id,
            @RequestHeader("If-Match") String version
    ) {
        return taskService.archive(
                userService.requireOwner(authentication),
                id,
                parseVersion(version)
        );
    }

    @PostMapping("/tasks/{id}/restore")
    TaskResponse restore(
            Authentication authentication,
            @PathVariable UUID id,
            @RequestHeader("If-Match") String version
    ) {
        return taskService.restore(
                userService.requireOwner(authentication),
                id,
                parseVersion(version)
        );
    }

    @PostMapping("/roaming/draw")
    ResponseEntity<TaskResponse> draw(Authentication authentication) {
        TaskResponse result = roamingService.draw(userService.requireOwner(authentication));
        if (result == null) {
            return ResponseEntity.noContent().build();
        }
        return ResponseEntity.ok(result);
    }

    private long parseVersion(String raw) {
        try {
            return Long.parseLong(raw.replace("\"", "").trim());
        } catch (NumberFormatException exception) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "无效的任务版本");
        }
    }
}
