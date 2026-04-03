package com.example.agentpoc.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@TestPropertySource(properties = {
    "spring.datasource.url=jdbc:h2:mem:agentpoc-test;MODE=MySQL;DB_CLOSE_DELAY=-1;DATABASE_TO_LOWER=TRUE",
    "spring.datasource.driver-class-name=org.h2.Driver",
    "spring.datasource.username=sa",
    "spring.datasource.password=",
    "spring.flyway.enabled=false",
    "workflow.persistence.enabled=false"
})
class AgentAsyncControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void shouldSubmitAsyncAndQueryStatusAndResult() throws Exception {
        String payload = "{\"task\":\"generate async api test task\",\"requestKey\":\"mvc-async-key-1\"}";

        MvcResult submitResult = mockMvc.perform(post("/api/agent/run-async")
                .contentType(MediaType.APPLICATION_JSON)
                .content(payload))
            .andExpect(status().isAccepted())
            .andExpect(jsonPath("$.requestId").isNotEmpty())
            .andExpect(jsonPath("$.traceId").isNotEmpty())
            .andReturn();

        JsonNode submitJson = objectMapper.readTree(submitResult.getResponse().getContentAsString());
        String requestId = submitJson.path("requestId").asText();

        mockMvc.perform(get("/api/agent/status/{requestId}", requestId))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.requestId").value(requestId))
            .andExpect(jsonPath("$.status").isNotEmpty())
            .andExpect(jsonPath("$.currentStage").isNotEmpty());

        MvcResult result = mockMvc.perform(get("/api/agent/result/{requestId}", requestId))
            .andReturn();

        int statusCode = result.getResponse().getStatus();
        assertThat(statusCode).isIn(200, 409);
        JsonNode resultJson = objectMapper.readTree(result.getResponse().getContentAsString());
        if (statusCode == 200) {
            assertThat(resultJson.path("requestId").asText()).isEqualTo(requestId);
            assertThat(resultJson.path("status").asText()).isNotBlank();
            assertThat(resultJson.path("result").asText()).isNotNull();
        } else {
            assertThat(resultJson.path("error").asText()).isEqualTo("RESULT_NOT_READY");
        }
    }

    @Test
    void shouldReturnSameRequestIdForSameRequestKey() throws Exception {
        String payload = "{\"task\":\"generate async api test task\",\"requestKey\":\"mvc-async-key-2\"}";

        MvcResult first = mockMvc.perform(post("/api/agent/run-async")
                .contentType(MediaType.APPLICATION_JSON)
                .content(payload))
            .andExpect(status().isAccepted())
            .andReturn();

        MvcResult second = mockMvc.perform(post("/api/agent/run-async")
                .contentType(MediaType.APPLICATION_JSON)
                .content(payload))
            .andExpect(status().isAccepted())
            .andReturn();

        String firstId = objectMapper.readTree(first.getResponse().getContentAsString()).path("requestId").asText();
        String secondId = objectMapper.readTree(second.getResponse().getContentAsString()).path("requestId").asText();

        assertThat(firstId).isEqualTo(secondId);
    }
}