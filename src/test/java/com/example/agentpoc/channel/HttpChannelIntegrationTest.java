package com.example.agentpoc.channel;

import com.example.agentpoc.api.RunTaskResponse;
import com.example.agentpoc.service.AgentOrchestratorService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.TestPropertySource;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@TestPropertySource(properties = {
    "channel.type=HTTP",
    "channel.http.base-url=http://127.0.0.1:${local.server.port}",
    "workflow.require-approval-before-deploy=false"
})
class HttpChannelIntegrationTest {

    @Autowired
    private AgentOrchestratorService orchestratorService;

    @Test
    void shouldRunWorkflowViaHttpChannel() {
        RunTaskResponse response = orchestratorService.run("给出自动化软件工厂的部署策略");

        assertThat(response.getRequestId()).isNotBlank();
        assertThat(response.getTraceId()).isNotBlank();
        assertThat(response.getResult()).isNotBlank();
    }
}
