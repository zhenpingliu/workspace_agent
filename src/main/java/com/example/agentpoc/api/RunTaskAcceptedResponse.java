package com.example.agentpoc.api;

import java.time.Instant;

public class RunTaskAcceptedResponse {

    private final String requestId;
    private final String traceId;
    private final String status;
    private final Instant submittedAt;

    public RunTaskAcceptedResponse(String requestId, String traceId, String status, Instant submittedAt) {
        this.requestId = requestId;
        this.traceId = traceId;
        this.status = status;
        this.submittedAt = submittedAt;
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

    public Instant getSubmittedAt() {
        return submittedAt;
    }
}
