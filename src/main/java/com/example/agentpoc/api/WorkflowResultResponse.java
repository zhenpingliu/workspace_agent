package com.example.agentpoc.api;

public class WorkflowResultResponse {

    private final String requestId;
    private final String traceId;
    private final String status;
    private final String result;

    public WorkflowResultResponse(String requestId, String traceId, String status, String result) {
        this.requestId = requestId;
        this.traceId = traceId;
        this.status = status;
        this.result = result;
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

    public String getResult() {
        return result;
    }
}
