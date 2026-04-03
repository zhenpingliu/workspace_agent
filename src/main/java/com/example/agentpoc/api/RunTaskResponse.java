package com.example.agentpoc.api;

public class RunTaskResponse {

    private String requestId;
    private String traceId;
    private String result;

    public RunTaskResponse(String requestId, String traceId, String result) {
        this.requestId = requestId;
        this.traceId = traceId;
        this.result = result;
    }

    public String getRequestId() {
        return requestId;
    }

    public String getTraceId() {
        return traceId;
    }

    public String getResult() {
        return result;
    }
}
