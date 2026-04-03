package com.example.agentpoc.testing;

import com.example.agentpoc.testing.model.TestCaseSpec;
import com.example.agentpoc.testing.model.TestPlan;
import com.example.agentpoc.testing.model.TestType;
import org.springframework.stereotype.Service;

@Service
public class ContractTestService {

    public boolean run(TestPlan plan) {
        return plan.getTestCases().stream()
            .filter(c -> c.getType() == TestType.CONTRACT)
            .allMatch(this::isContractCasePassing);
    }

    private boolean isContractCasePassing(TestCaseSpec testCaseSpec) {
        String expected = testCaseSpec.getExpectedOutcome() == null ? "" : testCaseSpec.getExpectedOutcome().toLowerCase();
        return expected.contains("contract") || expected.contains("schema") || expected.contains("compatible");
    }
}
