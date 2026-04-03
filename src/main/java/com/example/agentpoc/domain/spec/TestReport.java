package com.example.agentpoc.domain.spec;

import com.example.agentpoc.domain.base.IdentifiedEntity;
import com.example.agentpoc.domain.enums.TestStatus;
import com.example.agentpoc.domain.spec.sub.IntegrationTestSummary;
import com.example.agentpoc.domain.spec.sub.UnitTestSummary;
import com.example.agentpoc.domain.validation.DomainValidatable;
import com.example.agentpoc.domain.validation.ValidationResult;

import java.util.ArrayList;
import java.util.List;

public class TestReport extends IdentifiedEntity implements DomainValidatable {

    private String reportId;
    private String changeId;
    private UnitTestSummary unit;
    private IntegrationTestSummary integration;
    private List<String> securityFindings = new ArrayList<>();
    private TestStatus status;

    public String getReportId() {
        return reportId;
    }

    public void setReportId(String reportId) {
        this.reportId = reportId;
    }

    public String getChangeId() {
        return changeId;
    }

    public void setChangeId(String changeId) {
        this.changeId = changeId;
    }

    public UnitTestSummary getUnit() {
        return unit;
    }

    public void setUnit(UnitTestSummary unit) {
        this.unit = unit;
    }

    public IntegrationTestSummary getIntegration() {
        return integration;
    }

    public void setIntegration(IntegrationTestSummary integration) {
        this.integration = integration;
    }

    public List<String> getSecurityFindings() {
        return securityFindings;
    }

    public void setSecurityFindings(List<String> securityFindings) {
        this.securityFindings = securityFindings;
    }

    public TestStatus getStatus() {
        return status;
    }

    public void setStatus(TestStatus status) {
        this.status = status;
    }

    @Override
    public ValidationResult validate() {
        if (reportId == null || reportId.isBlank()) {
            return ValidationResult.fail("TEST_REPORT_ID_EMPTY", "reportId must not be blank", "reportId");
        }
        if (changeId == null || changeId.isBlank()) {
            return ValidationResult.fail("TEST_CHANGE_ID_EMPTY", "changeId must not be blank", "changeId");
        }
        if (unit == null) {
            return ValidationResult.fail("TEST_UNIT_EMPTY", "unit summary must not be null", "unit");
        }
        if (integration == null) {
            return ValidationResult.fail("TEST_INTEGRATION_EMPTY", "integration summary must not be null", "integration");
        }
        if (status == null) {
            return ValidationResult.fail("TEST_STATUS_EMPTY", "status must not be null", "status");
        }
        return ValidationResult.ok();
    }
}
