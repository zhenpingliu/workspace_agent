package com.example.agentpoc.agent;

import com.example.agentpoc.agent.executors.GatekeeperAgentExecutor;
import com.example.agentpoc.config.GatekeeperProperties;
import com.example.agentpoc.gatekeeper.GateAuditService;
import com.example.agentpoc.gatekeeper.GateRuleConfig;
import com.example.agentpoc.gatekeeper.GateRuleEngineService;
import com.example.agentpoc.gatekeeper.GateRuleType;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class GatekeeperAgentExecutorTest {

    private final GatekeeperAgentExecutor executor = new GatekeeperAgentExecutor(
        createRuleEngine(),
        createAuditService(),
        new ObjectMapper().findAndRegisterModules()
    );

    @Test
    void shouldReturnNoGoWhenQaContainsFailure() {
        AgentExecutionContext context = new AgentExecutionContext("req-1", "trace-1", "task");
        context.putOutput(AgentRole.QA, "测试失败，发现 critical 风险");

        String decision = executor.execute(context);

        assertThat(decision).startsWith("NO_GO");
    }

    @Test
    void shouldReturnGoWhenQaLooksHealthy() {
        AgentExecutionContext context = new AgentExecutionContext("req-1", "trace-1", "task");
        context.putOutput(AgentRole.QA, "测试全部通过，覆盖率 82%");

        String decision = executor.execute(context);

        assertThat(decision).isEqualTo("GO");
    }

    private GateRuleEngineService createRuleEngine() {
        GatekeeperProperties properties = new GatekeeperProperties();

        GateRuleConfig required = new GateRuleConfig();
        required.setId("qa-required");
        required.setType(GateRuleType.QA_MUST_EXIST);
        required.setBlocking(true);

        GateRuleConfig failure = new GateRuleConfig();
        failure.setId("no-failure");
        failure.setType(GateRuleType.QA_NO_FAILURE_KEYWORDS);
        failure.setBlocking(true);
        failure.setKeywords(List.of("失败", "failed"));

        GateRuleConfig risk = new GateRuleConfig();
        risk.setId("no-high-risk");
        risk.setType(GateRuleType.QA_NO_HIGH_RISK_KEYWORDS);
        risk.setBlocking(true);
        risk.setKeywords(List.of("critical", "高风险"));

        GateRuleConfig coverage = new GateRuleConfig();
        coverage.setId("min-coverage");
        coverage.setType(GateRuleType.MIN_TEST_COVERAGE);
        coverage.setBlocking(true);
        coverage.setThreshold(70.0);

        properties.setRules(List.of(required, failure, risk, coverage));
        return new GateRuleEngineService(properties);
    }

    private GateAuditService createAuditService() {
        GatekeeperProperties properties = new GatekeeperProperties();
        properties.setAuditEnabled(true);
        return new GateAuditService(properties);
    }
}
