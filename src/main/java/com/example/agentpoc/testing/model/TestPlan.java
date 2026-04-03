package com.example.agentpoc.testing.model;

import java.util.ArrayList;
import java.util.List;

public class TestPlan {

    private String requestId;
    private String traceId;
    private String suiteName;
    private String generatedBy;
    private String createdAt;
    private List<TestCaseSpec> testCases = new ArrayList<>();

    public String getRequestId() {
        return requestId;
    }

    public void setRequestId(String requestId) {
        this.requestId = requestId;
    }

    public String getTraceId() {
        return traceId;
    }

    public void setTraceId(String traceId) {
        this.traceId = traceId;
    }

    public String getSuiteName() {
        return suiteName;
    }

    public void setSuiteName(String suiteName) {
        this.suiteName = suiteName;
    }

    public String getGeneratedBy() {
        return generatedBy;
    }

    public void setGeneratedBy(String generatedBy) {
        this.generatedBy = generatedBy;
    }

    public String getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(String createdAt) {
        this.createdAt = createdAt;
    }

    public List<TestCaseSpec> getTestCases() {
        return testCases;
    }

    public void setTestCases(List<TestCaseSpec> testCases) {
        this.testCases = testCases;
    }
}
