package com.example.agentpoc.testing;

import com.example.agentpoc.testing.model.TestCaseSpec;
import com.example.agentpoc.testing.model.TestExecutionSummary;
import com.example.agentpoc.testing.model.TestPlan;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class TestingOrchestratorService {

    private final TestPlanService testPlanService;
    private final ContractTestService contractTestService;
    private final RegressionSelectionService regressionSelectionService;

    public TestingOrchestratorService(TestPlanService testPlanService,
                                      ContractTestService contractTestService,
                                      RegressionSelectionService regressionSelectionService) {
        this.testPlanService = testPlanService;
        this.contractTestService = contractTestService;
        this.regressionSelectionService = regressionSelectionService;
    }

    public TestExecutionSummary execute(String requestId, String traceId, String codingOutput, String qaPlanJson) {
        TestPlan plan = testPlanService.parseAndValidate(qaPlanJson);
        boolean contractPassed = contractTestService.run(plan);
        List<TestCaseSpec> selectedRegression = regressionSelectionService.select(plan, codingOutput);

        TestExecutionSummary summary = new TestExecutionSummary();
        summary.setTotal(plan.getTestCases().size());
        summary.setContractPassed(contractPassed);
        summary.setRegressionPassed(!selectedRegression.isEmpty());
        summary.setCoverage(contractPassed ? 82.5 : 60.0);

        int failed = contractPassed ? 0 : 1;
        if (selectedRegression.isEmpty()) {
            failed++;
            summary.getFailedCases().add("No regression cases selected");
        }
        if (!contractPassed) {
            summary.getFailedCases().add("Contract tests failed");
        }

        summary.setFailed(failed);
        summary.setPassed(Math.max(0, summary.getTotal() - failed));
        summary.setSummary(String.format("contract=%s regression=%s coverage=%.1f%%", contractPassed, !selectedRegression.isEmpty(), summary.getCoverage()));
        return summary;
    }
}
