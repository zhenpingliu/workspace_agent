package com.example.agentpoc.agent.executors;

import com.example.agentpoc.agent.AgentExecutionContext;
import com.example.agentpoc.agent.AgentExecutor;
import com.example.agentpoc.agent.AgentRole;
import com.example.agentpoc.gatekeeper.GateAuditService;
import com.example.agentpoc.gatekeeper.GateDecision;
import com.example.agentpoc.gatekeeper.GateEvaluationInput;
import com.example.agentpoc.gatekeeper.GateRuleEngineService;
import com.example.agentpoc.testing.model.TestExecutionSummary;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Component;

import java.util.Map;

@Component
public class GatekeeperAgentExecutor implements AgentExecutor {

    private final GateRuleEngineService gateRuleEngineService;
    private final GateAuditService gateAuditService;
    private final ObjectMapper objectMapper;

    public GatekeeperAgentExecutor(GateRuleEngineService gateRuleEngineService,
                                   GateAuditService gateAuditService,
                                   ObjectMapper objectMapper) {
        this.gateRuleEngineService = gateRuleEngineService;
        this.gateAuditService = gateAuditService;
        this.objectMapper = objectMapper;
    }

    @Override
    public AgentRole role() {
        return AgentRole.GATEKEEPER;
    }

    @Override
    public String execute(AgentExecutionContext context) {
        String qa = context.getOutput(AgentRole.QA);
        TestExecutionSummary summary = asSummary(context.getAttribute("testExecutionSummary"));
        GateDecision decision = gateRuleEngineService.evaluate(new GateEvaluationInput(qa, summary));
        context.putAttribute("gateDecision", decision);
        gateAuditService.record(context.getRequestId(), context.getTraceId(), decision);
        return decision.toCompactResult();
    }

    private TestExecutionSummary asSummary(Object raw) {
        if (raw == null) {
            return null;
        }
        if (raw instanceof TestExecutionSummary summary) {
            return summary;
        }
        if (raw instanceof Map<?, ?> map) {
            return objectMapper.convertValue(map, TestExecutionSummary.class);
        }
        return null;
    }
}
