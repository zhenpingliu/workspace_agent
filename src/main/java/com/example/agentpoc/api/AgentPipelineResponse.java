package com.example.agentpoc.api;

import java.util.List;

public class AgentPipelineResponse {

    private final String requestId;
    private final String traceId;
    private final String workflowStatus;
    private final String currentStage;
    private final List<AgentNodeStatusResponse> nodes;

    public AgentPipelineResponse(String requestId,
                                 String traceId,
                                 String workflowStatus,
                                 String currentStage,
                                 List<AgentNodeStatusResponse> nodes) {
        this.requestId = requestId;
        this.traceId = traceId;
        this.workflowStatus = workflowStatus;
        this.currentStage = currentStage;
        this.nodes = nodes;
    }

    public String getRequestId() {
        return requestId;
    }

    public String getTraceId() {
        return traceId;
    }

    public String getWorkflowStatus() {
        return workflowStatus;
    }

    public String getCurrentStage() {
        return currentStage;
    }

    public List<AgentNodeStatusResponse> getNodes() {
        return nodes;
    }
}
