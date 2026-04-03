package com.example.agentpoc.service;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest(properties = {
    "gatekeeper.rules[0].name=force-block-contract",
    "gatekeeper.rules[0].type=QA_NO_FAILURE_KEYWORDS",
    "gatekeeper.rules[0].enabled=true",
    "gatekeeper.rules[0].blocking=true",
    "gatekeeper.rules[0].keywords[0]=CONTRACT"
})
class AgentOrchestratorNoGoIntegrationTest {

    @Autowired
    private AgentOrchestratorService orchestratorService;

    @Test
    void shouldBlockWhenGateRulesNotSatisfied() {
        assertThatThrownBy(() -> orchestratorService.run("请提供包含critical风险的发布方案"))
            .isInstanceOf(IllegalStateException.class)
            .hasMessageContaining("Gatekeeper blocked deployment");
    }
}
