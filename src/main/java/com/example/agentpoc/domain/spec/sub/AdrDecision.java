package com.example.agentpoc.domain.spec.sub;

import java.util.ArrayList;
import java.util.List;

public class AdrDecision {

    private String decision;
    private List<String> options = new ArrayList<>();
    private String rationale;

    public String getDecision() {
        return decision;
    }

    public void setDecision(String decision) {
        this.decision = decision;
    }

    public List<String> getOptions() {
        return options;
    }

    public void setOptions(List<String> options) {
        this.options = options;
    }

    public String getRationale() {
        return rationale;
    }

    public void setRationale(String rationale) {
        this.rationale = rationale;
    }
}
