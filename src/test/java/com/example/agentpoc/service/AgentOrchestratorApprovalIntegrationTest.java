package com.example.agentpoc.service;

import com.example.agentpoc.api.RunTaskResponse;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.TestPropertySource;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@TestPropertySource(properties = {
    "workflow.require-approval-before-deploy=true",
    "workflow.approval-timeout-seconds=60"
})
class AgentOrchestratorApprovalIntegrationTest {

    @Autowired
    private AgentOrchestratorService orchestratorService;

    @Test
    void shouldReturnPendingThenApproveSuccessfully() {
        RunTaskResponse pending = orchestratorService.run("请给我一个软件工厂实施建议");

        assertThat(pending.getResult()).isEqualTo("PENDING_APPROVAL");
        assertThat(pending.getRequestId()).isNotBlank();

        RunTaskResponse approved = orchestratorService.approveDeployment(pending.getRequestId());
        assertThat(approved.getResult()).isNotBlank();
        assertThat(approved.getResult()).isNotEqualTo("PENDING_APPROVAL");
    }
}
