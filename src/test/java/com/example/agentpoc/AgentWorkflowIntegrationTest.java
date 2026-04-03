package com.example.agentpoc;

import com.example.agentpoc.api.RunTaskResponse;
import com.example.agentpoc.service.AgentOrchestratorService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
class AgentWorkflowIntegrationTest {

    @Autowired
    private AgentOrchestratorService orchestratorService;

    @Test
    void shouldCompleteTwoAgentWorkflow() {
        RunTaskResponse response = orchestratorService.run("请给出一个学习Java智能体开发的计划");

        assertThat(response).isNotNull();
        assertThat(response.getRequestId()).isNotBlank();
        assertThat(response.getTraceId()).isNotBlank();
        assertThat(response.getResult()).isNotBlank();
    }
}
