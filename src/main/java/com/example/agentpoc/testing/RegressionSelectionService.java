package com.example.agentpoc.testing;

import com.example.agentpoc.testing.model.TestCaseSpec;
import com.example.agentpoc.testing.model.TestPlan;
import com.example.agentpoc.testing.model.TestType;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

@Service
public class RegressionSelectionService {

    public List<TestCaseSpec> select(TestPlan plan, String codingOutput) {
        String normalized = codingOutput == null ? "" : codingOutput.toLowerCase();
        return plan.getTestCases().stream()
            .filter(c -> c.getType() == TestType.REGRESSION)
            .filter(c -> shouldInclude(c, normalized))
            .collect(Collectors.toList());
    }

    private boolean shouldInclude(TestCaseSpec testCase, String codingOutput) {
        if (codingOutput.contains("deploy") || codingOutput.contains("发布")) {
            return true;
        }
        return testCase.getTags().contains("regression");
    }
}
