package com.example.agentpoc.agent;

import com.example.agentpoc.channel.AgentChannel;
import com.example.agentpoc.testing.TestingOrchestratorService;
import com.example.agentpoc.testing.model.TestExecutionSummary;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
public class AgentPipelineService {

    private static final Logger log = LoggerFactory.getLogger(AgentPipelineService.class);

    private final AgentChannel agentChannel;
    private final TestingOrchestratorService testingOrchestratorService;

    public AgentPipelineService(AgentChannel agentChannel,
                                TestingOrchestratorService testingOrchestratorService) {
        this.agentChannel = agentChannel;
        this.testingOrchestratorService = testingOrchestratorService;
    }

    public AgentExecutionContext runUntilGate(String requestId, String traceId, String task) {
        AgentExecutionContext context = new AgentExecutionContext(requestId, traceId, task);

        executeStage(context, AgentRole.PRODUCT);
        executeStage(context, AgentRole.PLANNING);
        executeStage(context, AgentRole.ARCHITECTURE);
        executeStage(context, AgentRole.CODING);
        executeStage(context, AgentRole.QA);

        long testingStart = System.currentTimeMillis();
        log.info("event=stage_enter traceId={} requestId={} stage=TESTING", traceId, requestId);
        TestExecutionSummary summary = testingOrchestratorService.execute(
            requestId,
            traceId,
            context.getOutput(AgentRole.CODING),
            context.getOutput(AgentRole.QA)
        );
        context.putAttribute("testExecutionSummary", summary);
        log.info("event=stage_exit traceId={} requestId={} stage=TESTING durationMs={} summary={}",
            traceId,
            requestId,
            System.currentTimeMillis() - testingStart,
            summary.getSummary());

        executeStage(context, AgentRole.GATEKEEPER);
        return context;
    }

    public String runRelease(AgentExecutionContext context) {
        long start = System.currentTimeMillis();
        log.info("event=stage_enter traceId={} requestId={} stage={}", context.getTraceId(), context.getRequestId(), AgentRole.RELEASE);
        String output = agentChannel.execute(AgentRole.RELEASE, context);
        context.putOutput(AgentRole.RELEASE, output);
        log.info("event=stage_exit traceId={} requestId={} stage={} durationMs={}",
            context.getTraceId(),
            context.getRequestId(),
            AgentRole.RELEASE,
            System.currentTimeMillis() - start);
        return output;
    }

    private void executeStage(AgentExecutionContext context, AgentRole role) {
        long start = System.currentTimeMillis();
        log.info("event=stage_enter traceId={} requestId={} stage={}", context.getTraceId(), context.getRequestId(), role);
        String output = agentChannel.execute(role, context);
        context.putOutput(role, output);
        log.info("event=stage_exit traceId={} requestId={} stage={} durationMs={}",
            context.getTraceId(),
            context.getRequestId(),
            role,
            System.currentTimeMillis() - start);
    }
}
