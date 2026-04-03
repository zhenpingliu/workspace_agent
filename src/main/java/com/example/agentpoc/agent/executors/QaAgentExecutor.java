package com.example.agentpoc.agent.executors;

import com.example.agentpoc.agent.AgentExecutionContext;
import com.example.agentpoc.agent.AgentExecutor;
import com.example.agentpoc.agent.AgentRole;
import com.example.agentpoc.testing.TestPlanService;
import org.springframework.stereotype.Component;

@Component
public class QaAgentExecutor implements AgentExecutor {

    private final TestPlanService testPlanService;

    public QaAgentExecutor(TestPlanService testPlanService) {
        this.testPlanService = testPlanService;
    }

    @Override
    public AgentRole role() {
        return AgentRole.QA;
    }

    @Override
    public String execute(AgentExecutionContext context) {
        String codingOutput = context.getOutput(AgentRole.CODING);
        return testPlanService.createPlanJson(context.getRequestId(), context.getTraceId(), codingOutput);
    }
}
