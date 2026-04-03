package com.example.agentpoc.gatekeeper;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

public class GateAuditRecord {

    private final String requestId;
    private final String traceId;
    private final GateDecisionStatus status;
    private final List<String> hitRules;
    private final List<String> suggestions;
    private final String summary;
    private final Instant timestamp;

    public GateAuditRecord(String requestId, String traceId, GateDecision decision) {
        this.requestId = requestId;
        this.traceId = traceId;
        this.status = decision.getStatus();
        this.hitRules = new ArrayList<>(decision.getHitRules());
        this.suggestions = new ArrayList<>(decision.getSuggestions());
        this.summary = decision.getSummary();
        this.timestamp = Instant.now();
    }

    public String getRequestId() {
        return requestId;
    }

    public String getTraceId() {
        return traceId;
    }

    public GateDecisionStatus getStatus() {
        return status;
    }

    public List<String> getHitRules() {
        return hitRules;
    }

    public List<String> getSuggestions() {
        return suggestions;
    }

    public String getSummary() {
        return summary;
    }

    public Instant getTimestamp() {
        return timestamp;
    }
}
