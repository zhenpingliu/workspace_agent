package com.example.agentpoc.comm;

public record TaskDecomposedEvent(String requestId, String traceId, String decomposedTask) {
}
