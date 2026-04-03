package com.example.agentpoc.domain;

import com.example.agentpoc.domain.enums.RiskLevel;
import com.example.agentpoc.domain.enums.WorkflowStage;
import com.example.agentpoc.domain.spec.RequirementSpec;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class DomainValidationAndEnumTest {

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Test
    void requirementSpecValidateShouldFailWhenTitleMissing() {
        RequirementSpec spec = new RequirementSpec();
        spec.setBusinessGoal("goal");
        spec.setPriority(RiskLevel.MEDIUM);

        var result = spec.validate();

        assertThat(result.isValid()).isFalse();
        assertThat(result.getErrorCode()).isEqualTo("REQ_TITLE_EMPTY");
    }

    @Test
    void workflowStageShouldRejectInvalidValue() {
        assertThatThrownBy(() -> WorkflowStage.valueOf("INVALID_STAGE"))
            .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void riskLevelShouldDeserializeValidValue() throws Exception {
        RiskLevel level = objectMapper.readValue("\"HIGH\"", RiskLevel.class);
        assertThat(level).isEqualTo(RiskLevel.HIGH);
    }
}
