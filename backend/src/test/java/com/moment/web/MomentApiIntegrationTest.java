package com.moment.web;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.moment.task.TaskType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.Map;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;

@SpringBootTest(properties = {
        "moment.owner.email=owner@example.test",
        "moment.owner.password=test-password",
        "moment.owner.timezone=Asia/Shanghai"
})
@AutoConfigureMockMvc
@ActiveProfiles("test")
class MomentApiIntegrationTest {
    @Autowired
    private MockMvc mvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @BeforeEach
    void clearTasks() {
        jdbcTemplate.update("DELETE FROM moment_task");
        jdbcTemplate.update("UPDATE app_user SET last_roaming_task_id = NULL");
    }

    @Test
    void unauthenticatedRequestIsRejected() throws Exception {
        mvc.perform(get("/api/dashboard"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void healthEndpointIsPublicAndReportsUp() throws Exception {
        mvc.perform(get("/api/actuator/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"));
    }

    @Test
    void backendDoesNotDuplicateEdgeHstsHeader() throws Exception {
        mvc.perform(get("/api/actuator/health")
                        .secure(true)
                        .header("X-Forwarded-Proto", "https"))
                .andExpect(status().isOk())
                .andExpect(header().doesNotExist("Strict-Transport-Security"));
    }

    @Test
    void realLoginCreatesAnAuthenticatedSession() throws Exception {
        var loginResult = mvc.perform(post("/api/auth/login")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "email", "owner@example.test",
                                "password", "test-password"
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("owner@example.test"))
                .andReturn();

        mvc.perform(get("/api/auth/me")
                        .cookie(loginResult.getResponse().getCookie("MOMENT_SESSION")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.timezone").value("Asia/Shanghai"));
    }

    @Test
    @WithMockUser(username = "owner@example.test")
    void titleOnlyTaskBecomesCurrentTask() throws Exception {
        mvc.perform(post("/api/tasks")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "title", "Write the first task",
                                "type", "NORMAL"
                        ))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.title").value("Write the first task"))
                .andExpect(jsonPath("$.status").value("PENDING"));

        mvc.perform(get("/api/dashboard"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.mode").value("NORMAL"))
                .andExpect(jsonPath("$.currentTask.title").value("Write the first task"));
    }

    @Test
    @WithMockUser(username = "owner@example.test")
    void overlappingExecutionBlocksAreRejected() throws Exception {
        ZoneId zoneId = ZoneId.of("Asia/Shanghai");
        ZonedDateTime start = ZonedDateTime.now(zoneId).plusMinutes(10);
        ZonedDateTime end = start.plusMinutes(30);
        if (!start.toLocalDate().equals(end.toLocalDate())) {
            start = start.toLocalDate().plusDays(1).atTime(0, 10).atZone(zoneId);
            end = start.plusMinutes(30);
        }
        createScheduledTask("First", start, end).andExpect(status().isCreated());

        createScheduledTask("Second", start.plusMinutes(5), end.plusMinutes(5))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("TASK_SCHEDULE_OVERLAP"));
    }

    @Test
    @WithMockUser(username = "owner@example.test")
    void roamingTaskWithDeadlineIsRejected() throws Exception {
        mvc.perform(post("/api/tasks")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "title", "Read",
                                "type", "ROAMING",
                                "deadlineAt", Instant.now().plusSeconds(3600).toString()
                        ))))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("TASK_VALIDATION_FAILED"));
    }

    @Test
    @WithMockUser(username = "owner@example.test")
    void staleTaskVersionIsRejected() throws Exception {
        String body = mvc.perform(post("/api/tasks")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "title", "Original",
                                "type", "NORMAL"
                        ))))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();
        var created = objectMapper.readTree(body);
        String taskId = created.get("id").asText();

        mvc.perform(put("/api/tasks/{id}", taskId)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "title", "Changed",
                                "type", "NORMAL",
                                "version", 1
                        ))))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("TASK_VERSION_CONFLICT"));
    }

    @Test
    @WithMockUser(username = "owner@example.test")
    void successfulTaskUpdateIncrementsVersion() throws Exception {
        String body = mvc.perform(post("/api/tasks")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "title", "Original",
                                "type", "NORMAL"
                        ))))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();
        String taskId = objectMapper.readTree(body).get("id").asText();

        mvc.perform(put("/api/tasks/{id}", taskId)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "title", "Changed",
                                "type", "NORMAL",
                                "version", 0
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Changed"))
                .andExpect(jsonPath("$.version").value(1));
    }

    @Test
    @WithMockUser(username = "owner@example.test")
    void roamingDrawReturnsNoContentWhenPoolIsEmpty() throws Exception {
        mvc.perform(post("/api/roaming/draw").with(csrf()))
                .andExpect(status().isNoContent())
                .andExpect(content().string(""));
    }

    private org.springframework.test.web.servlet.ResultActions createScheduledTask(
            String title,
            ZonedDateTime start,
            ZonedDateTime end
    ) throws Exception {
        return mvc.perform(post("/api/tasks")
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of(
                        "title", title,
                        "type", TaskType.NORMAL.name(),
                        "scheduledStartAt", start.toInstant().toString(),
                        "scheduledEndAt", end.toInstant().toString()
                ))));
    }
}
