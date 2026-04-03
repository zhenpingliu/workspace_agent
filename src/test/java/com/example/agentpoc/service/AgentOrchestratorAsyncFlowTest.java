package com.example.agentpoc.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.example.agentpoc.api.RunTaskAcceptedResponse;
import com.example.agentpoc.api.WorkflowResultResponse;
import com.example.agentpoc.api.WorkflowStatusResponse;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.TestPropertySource;

@SpringBootTest
@TestPropertySource(properties = {
    "spring.datasource.url=jdbc:h2:mem:agentpoc-service-async-test;MODE=MySQL;DB_CLOSE_DELAY=-1;DATABASE_TO_LOWER=TRUE",
    "spring.datasource.driver-class-name=org.h2.Driver",
    "spring.datasource.username=sa",
    "spring.datasource.password=",
    "spring.flyway.enabled=false",
    "workflow.persistence.enabled=false"
})
class AgentOrchestratorAsyncFlowTest {

    @Autowired
    private AgentOrchestratorService orchestratorService;

    @Test
    void shouldSubmitAsyncAndEventuallyReturnResult() throws Exception {
        RunTaskAcceptedResponse accepted = orchestratorService.runAsync("generate async orchestrator validation task", "itest-async-key-1");

        assertThat(accepted).isNotNull();
        assertThat(accepted.getRequestId()).isNotBlank();
        assertThat(accepted.getTraceId()).isNotBlank();
        assertThat(accepted.getStatus()).isNotBlank();

        WorkflowStatusResponse status = null;
        for (int i = 0; i < 50; i++) {
            status = orchestratorService.getStatus(accepted.getRequestId());
            if ("DONE".equals(status.getStatus()) || "FAILED".equals(status.getStatus()) || "BLOCKED_APPROVAL".equals(status.getStatus())) {
                break;
            }
            Thread.sleep(100);
        }

        assertThat(status).isNotNull();
        assertThat(status.getRequestId()).isEqualTo(accepted.getRequestId());

        try {
            WorkflowResultResponse result = orchestratorService.getResult(accepted.getRequestId());
            assertThat(result).isNotNull();
            assertThat(result.getRequestId()).isEqualTo(accepted.getRequestId());
            assertThat(result.getStatus()).isIn("DONE", "FAILED", "BLOCKED_APPROVAL");
            assertThat(result.getResult()).isNotNull();
        } catch (IllegalStateException ex) {
            assertThat(ex.getMessage()).isEqualTo("RESULT_NOT_READY");
        }
    }

    @Test
    void shouldDeduplicateByRequestKeyInMemoryMode() {
        RunTaskAcceptedResponse first = orchestratorService.runAsync("generate idempotent task", "itest-dup-key-1");
        RunTaskAcceptedResponse second = orchestratorService.runAsync("generate idempotent task", "itest-dup-key-1");

        assertThat(first.getRequestId()).isEqualTo(second.getRequestId());
    }
}