package com.example.agentpoc.gatekeeper;

import java.util.ArrayList;
import java.util.List;

public class GateDecision {

    private GateDecisionStatus status;
    private final List<String> hitRules = new ArrayList<>();
    private final List<String> suggestions = new ArrayList<>();
    private String summary;

    public GateDecisionStatus getStatus() {
        return status;
    }

    public void setStatus(GateDecisionStatus status) {
        this.status = status;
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

    public void setSummary(String summary) {
        this.summary = summary;
    }

    public String toCompactResult() {
        if (status == GateDecisionStatus.GO) {
            return "GO";
        }
        return "NO_GO: " + (summary == null ? "blocked by gate rules" : summary);
    }
}
