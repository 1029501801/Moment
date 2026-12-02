package com.moment.push;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class PushPayloadFactoryTest {
    @Test
    void serializesTaskTitleAsValidJson() throws Exception {
        PushPayloadFactory factory = new PushPayloadFactory(new ObjectMapper());
        UUID taskId = UUID.fromString("00000000-0000-0000-0000-000000000123");

        String payload = factory.create("Line one\nLine \"two\"", taskId);
        var parsed = new ObjectMapper().readTree(payload);

        assertThat(parsed.get("body").asText()).isEqualTo("Line one\nLine \"two\"");
        assertThat(parsed.get("taskId").asText()).isEqualTo(taskId.toString());
        assertThat(parsed.get("url").asText()).isEqualTo("/");
    }
}
