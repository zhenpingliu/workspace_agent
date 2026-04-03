package com.example.agentpoc.comm;

public record TaskSubmittedEvent(String requestId, String traceId, String task) {
}
