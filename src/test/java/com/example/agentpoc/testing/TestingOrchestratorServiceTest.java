package com.example.agentpoc.testing;

import com.example.agentpoc.domain.validation.SchemaValidationService;
import com.example.agentpoc.testing.model.TestExecutionSummary;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class TestingOrchestratorServiceTest {

    private final ObjectMapper objectMapper = new ObjectMapper().findAndRegisterModules();
    private final SchemaValidationService schemaValidationService = new SchemaValidationService();

    @Test
    void shouldProduceExecutionSummary() {
        schemaValidationService.init();
        TestPlanService testPlanService = new TestPlanService(objectMapper, schemaValidationService);
        TestingOrchestratorService orchestratorService = new TestingOrchestratorService(
            testPlanService,
            new ContractTestService(),
            new RegressionSelectionService()
        );

        String planJson = testPlanService.createPlanJson("req-2", "trace-2", "发布改动");
        TestExecutionSummary summary = orchestratorService.execute("req-2", "trace-2", "发布改动", planJson);

        assertThat(summary.getTotal()).isGreaterThan(0);
        assertThat(summary.isContractPassed()).isTrue();
        assertThat(summary.isRegressionPassed()).isTrue();
        assertThat(summary.getSummary()).contains("contract=true");
    }
}
