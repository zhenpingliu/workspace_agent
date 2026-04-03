package com.example.agentpoc.gatekeeper;

import com.example.agentpoc.testing.model.TestExecutionSummary;

public class GateEvaluationInput {

    private final String qaOutput;
    private final TestExecutionSummary testExecutionSummary;

    public GateEvaluationInput(String qaOutput, TestExecutionSummary testExecutionSummary) {
        this.qaOutput = qaOutput;
        this.testExecutionSummary = testExecutionSummary;
    }

    public String getQaOutput() {
        return qaOutput;
    }

    public TestExecutionSummary getTestExecutionSummary() {
        return testExecutionSummary;
    }
}
