package com.example.agentpoc.workflow;

import com.example.agentpoc.domain.enums.WorkflowStage;

import java.time.Instant;

public class WorkflowExecution {

    private final String requestId;
    private final String traceId;
    private final Instant createdAt;
    private WorkflowStage currentStage;
    private WorkflowRunStatus status;
    private String failureReason;
    private Instant approvalDeadline;

    public WorkflowExecution(String requestId, String traceId, WorkflowStage currentStage, WorkflowRunStatus status) {
        this.requestId = requestId;
        this.traceId = traceId;
        this.currentStage = currentStage;
        this.status = status;
        this.createdAt = Instant.now();
    }

    public String getRequestId() {
        return requestId;
    }

    public String getTraceId() {
        return traceId;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public WorkflowStage getCurrentStage() {
        return currentStage;
    }

    public void setCurrentStage(WorkflowStage currentStage) {
        this.currentStage = currentStage;
    }

    public WorkflowRunStatus getStatus() {
        return status;
    }

    public void setStatus(WorkflowRunStatus status) {
        this.status = status;
    }

    public String getFailureReason() {
        return failureReason;
    }

    public void setFailureReason(String failureReason) {
        this.failureReason = failureReason;
    }

    public Instant getApprovalDeadline() {
        return approvalDeadline;
    }

    public void setApprovalDeadline(Instant approvalDeadline) {
        this.approvalDeadline = approvalDeadline;
    }
}
