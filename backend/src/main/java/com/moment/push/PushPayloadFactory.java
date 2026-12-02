package com.moment.push;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.UUID;

@Component
public class PushPayloadFactory {
    private final ObjectMapper objectMapper;

    public PushPayloadFactory(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    public String create(String taskTitle, UUID taskId) {
        try {
            return objectMapper.writeValueAsString(Map.of(
                    "title", "计划开始",
                    "body", taskTitle,
                    "url", "/",
                    "taskId", taskId.toString()
            ));
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("Unable to create push payload", exception);
        }
    }
}
