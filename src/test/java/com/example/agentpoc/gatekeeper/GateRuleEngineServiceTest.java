package com.example.agentpoc.gatekeeper;

import com.example.agentpoc.config.GatekeeperProperties;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class GateRuleEngineServiceTest {

    @Test
    void shouldReturnGoWhenNoRulesConfigured() {
        GatekeeperProperties properties = new GatekeeperProperties();
        properties.setEnabled(true);
        properties.setRules(List.of());

        GateRuleEngineService engine = new GateRuleEngineService(properties);
        GateDecision decision = engine.evaluate(new GateEvaluationInput("qa content", null));

        assertThat(decision.getStatus()).isEqualTo(GateDecisionStatus.GO);
    }

    @Test
    void shouldBlockWhenCoverageBelowThreshold() {
        GatekeeperProperties properties = new GatekeeperProperties();
        GateRuleConfig rule = new GateRuleConfig();
        rule.setId("min-coverage");
        rule.setType(GateRuleType.MIN_TEST_COVERAGE);
        rule.setBlocking(true);
        rule.setThreshold(80.0);
        properties.setRules(List.of(rule));

        GateRuleEngineService engine = new GateRuleEngineService(properties);
        GateDecision decision = engine.evaluate(new GateEvaluationInput("coverage: 72%", null));

        assertThat(decision.getStatus()).isEqualTo(GateDecisionStatus.NO_GO);
        assertThat(decision.getHitRules()).contains("min-coverage");
    }

    @Test
    void shouldOnlyWarnForNonBlockingRule() {
        GatekeeperProperties properties = new GatekeeperProperties();
        GateRuleConfig rule = new GateRuleConfig();
        rule.setId("warn-only");
        rule.setType(GateRuleType.QA_NO_FAILURE_KEYWORDS);
        rule.setBlocking(false);
        rule.setKeywords(List.of("failed"));
        properties.setRules(List.of(rule));

        GateRuleEngineService engine = new GateRuleEngineService(properties);
        GateDecision decision = engine.evaluate(new GateEvaluationInput("one test failed", null));

        assertThat(decision.getStatus()).isEqualTo(GateDecisionStatus.GO);
        assertThat(decision.getHitRules()).contains("warn-only");
    }
}
