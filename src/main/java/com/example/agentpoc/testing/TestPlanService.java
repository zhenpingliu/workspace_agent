package com.example.agentpoc.testing;

import com.example.agentpoc.domain.validation.SchemaDocumentType;
import com.example.agentpoc.domain.validation.SchemaValidationResult;
import com.example.agentpoc.domain.validation.SchemaValidationService;
import com.example.agentpoc.testing.model.TestCaseSpec;
import com.example.agentpoc.testing.model.TestPlan;
import com.example.agentpoc.testing.model.TestType;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;

@Service
public class TestPlanService {

    private final ObjectMapper objectMapper;
    private final SchemaValidationService schemaValidationService;

    public TestPlanService(ObjectMapper objectMapper, SchemaValidationService schemaValidationService) {
        this.objectMapper = objectMapper;
        this.schemaValidationService = schemaValidationService;
    }

    public String createPlanJson(String requestId, String traceId, String codingOutput) {
        TestPlan plan = new TestPlan();
        plan.setRequestId(requestId);
        plan.setTraceId(traceId);
        plan.setSuiteName("factory-regression-suite");
        plan.setGeneratedBy("QA_AGENT");
        plan.setCreatedAt(Instant.now().toString());

        TestCaseSpec c1 = createCase("TC-UNIT-1", "核心服务单测", TestType.UNIT, "P1", "All unit assertions pass", List.of("smoke", "unit"));
        TestCaseSpec c2 = createCase("TC-INT-1", "主流程集成测试", TestType.INTEGRATION, "P1", "Workflow reaches DONE", List.of("integration"));
        TestCaseSpec c3 = createCase("TC-CONTRACT-1", "契约兼容测试", TestType.CONTRACT, "P0", "Contract schema remains compatible", List.of("contract"));
        TestCaseSpec c4 = createCase("TC-REG-1", "回归关键路径测试", TestType.REGRESSION, "P0", "No regression on key path", List.of("regression"));
        plan.setTestCases(List.of(c1, c2, c3, c4));

        try {
            return objectMapper.writeValueAsString(plan);
        } catch (Exception ex) {
            throw new IllegalStateException("Failed to create test plan json", ex);
        }
    }

    public TestPlan parseAndValidate(String planJson) {
        try {
            JsonNode node = objectMapper.readTree(planJson);
            SchemaValidationResult result = schemaValidationService.validate(SchemaDocumentType.TEST_PLAN, node);
            if (!result.isValid()) {
                throw new IllegalStateException("Invalid test plan: " + result.getMessage());
            }
            return objectMapper.treeToValue(node, TestPlan.class);
        } catch (Exception ex) {
            throw new IllegalStateException("Failed to parse test plan", ex);
        }
    }

    private TestCaseSpec createCase(String id, String name, TestType type, String priority, String expected, List<String> tags) {
        TestCaseSpec spec = new TestCaseSpec();
        spec.setId(id);
        spec.setName(name);
        spec.setType(type);
        spec.setPriority(priority);
        spec.setExpectedOutcome(expected);
        spec.setTags(tags);
        return spec;
    }
}
