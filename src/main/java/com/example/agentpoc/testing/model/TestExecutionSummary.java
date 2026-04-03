package com.example.agentpoc.testing.model;

import java.util.ArrayList;
import java.util.List;

public class TestExecutionSummary {

    private int total;
    private int passed;
    private int failed;
    private boolean contractPassed;
    private boolean regressionPassed;
    private double coverage;
    private List<String> failedCases = new ArrayList<>();
    private String summary;

    public int getTotal() {
        return total;
    }

    public void setTotal(int total) {
        this.total = total;
    }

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

    public boolean isContractPassed() {
        return contractPassed;
    }

    public void setContractPassed(boolean contractPassed) {
        this.contractPassed = contractPassed;
    }

    public boolean isRegressionPassed() {
        return regressionPassed;
    }

    public void setRegressionPassed(boolean regressionPassed) {
        this.regressionPassed = regressionPassed;
    }

    public double getCoverage() {
        return coverage;
    }

    public void setCoverage(double coverage) {
        this.coverage = coverage;
    }

    public List<String> getFailedCases() {
        return failedCases;
    }

    public void setFailedCases(List<String> failedCases) {
        this.failedCases = failedCases;
    }

    public String getSummary() {
        return summary;
    }

    public void setSummary(String summary) {
        this.summary = summary;
    }
}
