package com.example.agentpoc.api;

import java.time.Instant;

public class TaskSummaryResponse {

    private final String requestId;
    private final String traceId;
    private final String status;
    private final String currentStage;
    private final String failureReason;
    private final Instant createdAt;
    private Instant updatedAt;

    public TaskSummaryResponse(String requestId,
                               String traceId,
                               String status,
                               String currentStage,
                               String failureReason,
                               Instant createdAt) {
        this(requestId, traceId, status, currentStage, failureReason, createdAt, null);
    }

    public TaskSummaryResponse(String requestId,
                               String traceId,
                               String status,
                               String currentStage,
                               String failureReason,
                               Instant createdAt,
                               Instant updatedAt) {
        this.requestId = requestId;
        this.traceId = traceId;
        this.status = status;
        this.currentStage = currentStage;
        this.failureReason = failureReason;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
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

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(Instant updatedAt) {
        this.updatedAt = updatedAt;
    }
}
