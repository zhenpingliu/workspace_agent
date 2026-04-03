package com.example.agentpoc.testing;

import com.example.agentpoc.domain.validation.SchemaValidationService;
import com.example.agentpoc.testing.model.TestPlan;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class TestPlanServiceTest {

    private final ObjectMapper objectMapper = new ObjectMapper().findAndRegisterModules();
    private final SchemaValidationService schemaValidationService = new SchemaValidationService();
    private final TestPlanService testPlanService;

    TestPlanServiceTest() {
        schemaValidationService.init();
        this.testPlanService = new TestPlanService(objectMapper, schemaValidationService);
    }

    @Test
    void shouldGenerateAndValidateStructuredPlan() {
        String json = testPlanService.createPlanJson("req-1", "trace-1", "coding output");
        TestPlan plan = testPlanService.parseAndValidate(json);

        assertThat(plan.getRequestId()).isEqualTo("req-1");
        assertThat(plan.getTestCases()).isNotEmpty();
        assertThat(plan.getSuiteName()).isEqualTo("factory-regression-suite");
    }
}
