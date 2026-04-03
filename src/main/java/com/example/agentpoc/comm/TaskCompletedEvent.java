package com.example.agentpoc.comm;

public record TaskCompletedEvent(String requestId, String traceId, String result) {
}
