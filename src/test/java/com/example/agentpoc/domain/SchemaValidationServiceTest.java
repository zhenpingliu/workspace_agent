package com.example.agentpoc.domain;

import com.example.agentpoc.domain.validation.SchemaDocumentType;
import com.example.agentpoc.domain.validation.SchemaValidationService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
class SchemaValidationServiceTest {

    @Autowired
    private SchemaValidationService schemaValidationService;

    @Autowired
    private ObjectMapper objectMapper;

    @ParameterizedTest
    @MethodSource("samples")
    void shouldValidateJsonAgainstSchema(SchemaDocumentType type, String json, boolean expectedValid) throws Exception {
        JsonNode node = objectMapper.readTree(json);
        var result = schemaValidationService.validate(type, node);
        assertThat(result.isValid()).isEqualTo(expectedValid);
    }

    static Stream<org.junit.jupiter.params.provider.Arguments> samples() {
        String trace = "\"traceContext\":{\"requirementId\":\"req-1\",\"traceId\":\"trace-1\",\"createdAt\":\"2026-04-02T00:00:00Z\"}";

        return Stream.of(
            org.junit.jupiter.params.provider.Arguments.of(
                SchemaDocumentType.REQUIREMENT_SPEC,
                "{" + "\"id\":\"r1\",\"schemaVersion\":\"v1\"," + trace + ",\"title\":\"t\",\"businessGoal\":\"g\",\"priority\":\"MEDIUM\"}",
                true
            ),
            org.junit.jupiter.params.provider.Arguments.of(
                SchemaDocumentType.REQUIREMENT_SPEC,
                "{" + "\"id\":\"r1\",\"schemaVersion\":\"v1\"," + trace + ",\"businessGoal\":\"g\",\"priority\":\"MEDIUM\"}",
                false
            ),
            org.junit.jupiter.params.provider.Arguments.of(
                SchemaDocumentType.TASK_PLAN,
                "{" + "\"id\":\"p1\",\"schemaVersion\":\"v1\"," + trace + ",\"planId\":\"p1\",\"requirementId\":\"req-1\",\"tasks\":[{\"taskId\":\"t1\",\"title\":\"setup\"}]}",
                true
            ),
            org.junit.jupiter.params.provider.Arguments.of(
                SchemaDocumentType.TASK_PLAN,
                "{" + "\"id\":\"p1\",\"schemaVersion\":\"v1\"," + trace + ",\"planId\":\"p1\",\"requirementId\":\"req-1\",\"tasks\":[]}",
                false
            ),
            org.junit.jupiter.params.provider.Arguments.of(
                SchemaDocumentType.ARCHITECTURE_SPEC,
                "{" + "\"id\":\"a1\",\"schemaVersion\":\"v1\"," + trace + ",\"architectureId\":\"a1\",\"requirementId\":\"req-1\",\"dataModel\":[\"RequirementSpec\"]}",
                true
            ),
            org.junit.jupiter.params.provider.Arguments.of(
                SchemaDocumentType.ARCHITECTURE_SPEC,
                "{" + "\"id\":\"a1\",\"schemaVersion\":\"v1\"," + trace + ",\"architectureId\":\"a1\",\"requirementId\":\"req-1\",\"dataModel\":[]}",
                false
            ),
            org.junit.jupiter.params.provider.Arguments.of(
                SchemaDocumentType.CODE_CHANGE_SET,
                "{" + "\"id\":\"c1\",\"schemaVersion\":\"v1\"," + trace + ",\"changeId\":\"c1\",\"taskId\":\"t1\",\"files\":[\"A.java\"],\"rollbackPlan\":\"revert\"}",
                true
            ),
            org.junit.jupiter.params.provider.Arguments.of(
                SchemaDocumentType.CODE_CHANGE_SET,
                "{" + "\"id\":\"c1\",\"schemaVersion\":\"v1\"," + trace + ",\"changeId\":\"c1\",\"taskId\":\"t1\",\"files\":[\"A.java\"]}",
                false
            ),
            org.junit.jupiter.params.provider.Arguments.of(
                SchemaDocumentType.TEST_REPORT,
                "{" + "\"id\":\"tr1\",\"schemaVersion\":\"v1\"," + trace + ",\"reportId\":\"tr1\",\"changeId\":\"c1\",\"unit\":{},\"integration\":{},\"status\":\"PASS\"}",
                true
            ),
            org.junit.jupiter.params.provider.Arguments.of(
                SchemaDocumentType.TEST_REPORT,
                "{" + "\"id\":\"tr1\",\"schemaVersion\":\"v1\"," + trace + ",\"reportId\":\"tr1\",\"changeId\":\"c1\",\"unit\":{},\"integration\":{}}",
                false
            ),
            org.junit.jupiter.params.provider.Arguments.of(
                SchemaDocumentType.DEPLOYMENT_RECORD,
                "{" + "\"id\":\"d1\",\"schemaVersion\":\"v1\"," + trace + ",\"deployId\":\"d1\",\"changeId\":\"c1\",\"environment\":\"DEV\",\"strategy\":\"ROLLING\",\"status\":\"SUCCESS\"}",
                true
            ),
            org.junit.jupiter.params.provider.Arguments.of(
                SchemaDocumentType.DEPLOYMENT_RECORD,
                "{" + "\"id\":\"d1\",\"schemaVersion\":\"v1\"," + trace + ",\"deployId\":\"d1\",\"changeId\":\"c1\",\"environment\":\"UNKNOWN\",\"strategy\":\"ROLLING\",\"status\":\"SUCCESS\"}",
                false
            )
        );
    }
}
