package com.example.agentpoc.gatekeeper;

public enum GateRuleType {
    QA_MUST_EXIST,
    QA_NO_FAILURE_KEYWORDS,
    QA_NO_HIGH_RISK_KEYWORDS,
    MIN_TEST_COVERAGE,
    CONTRACT_MUST_PASS,
    REGRESSION_MUST_PASS
}
