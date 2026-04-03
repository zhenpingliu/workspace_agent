package com.example.agentpoc.api;

import java.time.Instant;

public class WorkflowStatusResponse {

    private final String requestId;
    private final String traceId;
    private final String status;
    private final String currentStage;
    private final String failureReason;
    private final Instant createdAt;
    private final Instant approvalDeadline;

    public WorkflowStatusResponse(String requestId,
                                  String traceId,
                                  String status,
                                  String currentStage,
                                  String failureReason,
                                  Instant createdAt,
                                  Instant approvalDeadline) {
        this.requestId = requestId;
        this.traceId = traceId;
        this.status = status;
        this.currentStage = currentStage;
        this.failureReason = failureReason;
        this.createdAt = createdAt;
        this.approvalDeadline = approvalDeadline;
    }

    public String getRequestId() {
        return requestId;
    }

    public String getTraceId() {
        return traceId;
    }

    public String getStatus() {
        return status;
    }

    public String getCurrentStage() {
        return currentStage;
    }

    public String getFailureReason() {
        return failureReason;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getApprovalDeadline() {
        return approvalDeadline;
    }
}
