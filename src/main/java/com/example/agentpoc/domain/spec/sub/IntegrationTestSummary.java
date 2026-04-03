package com.example.agentpoc.domain.spec.sub;

public class IntegrationTestSummary {

    private int passed;
    private int failed;

    public int getPassed() {
        return passed;
    }

    public void setPassed(int passed) {
        this.passed = passed;
    }

    public int getFailed() {
        return failed;
    }

    public void setFailed(int failed) {
        this.failed = failed;
    }
}
