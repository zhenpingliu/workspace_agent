package com.example.agentpoc.domain.base;

import java.time.Instant;

public class TraceContext {

    private String requirementId;
    private String traceId;
    private Instant createdAt;

    public TraceContext() {
    }

    public TraceContext(String requirementId, String traceId, Instant createdAt) {
        this.requirementId = requirementId;
        this.traceId = traceId;
        this.createdAt = createdAt;
    }

    public String getRequirementId() {
        return requirementId;
    }

    public void setRequirementId(String requirementId) {
        this.requirementId = requirementId;
    }

    public String getTraceId() {
        return traceId;
    }

    public void setTraceId(String traceId) {
        this.traceId = traceId;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }
}
