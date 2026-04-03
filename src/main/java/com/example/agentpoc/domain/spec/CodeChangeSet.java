package com.example.agentpoc.domain.spec;

import com.example.agentpoc.domain.base.IdentifiedEntity;
import com.example.agentpoc.domain.enums.RiskLevel;
import com.example.agentpoc.domain.validation.DomainValidatable;
import com.example.agentpoc.domain.validation.ValidationResult;

import java.util.ArrayList;
import java.util.List;

public class CodeChangeSet extends IdentifiedEntity implements DomainValidatable {

    private String changeId;
    private String taskId;
    private List<String> files = new ArrayList<>();
    private List<String> testsAdded = new ArrayList<>();
    private RiskLevel riskLevel;
    private String rollbackPlan;

    public String getChangeId() {
        return changeId;
    }

    public void setChangeId(String changeId) {
        this.changeId = changeId;
    }

    public String getTaskId() {
        return taskId;
    }

    public void setTaskId(String taskId) {
        this.taskId = taskId;
    }

    public List<String> getFiles() {
        return files;
    }

    public void setFiles(List<String> files) {
        this.files = files;
    }

    public List<String> getTestsAdded() {
        return testsAdded;
    }

    public void setTestsAdded(List<String> testsAdded) {
        this.testsAdded = testsAdded;
    }

    public RiskLevel getRiskLevel() {
        return riskLevel;
    }

    public void setRiskLevel(RiskLevel riskLevel) {
        this.riskLevel = riskLevel;
    }

    public String getRollbackPlan() {
        return rollbackPlan;
    }

    public void setRollbackPlan(String rollbackPlan) {
        this.rollbackPlan = rollbackPlan;
    }

    @Override
    public ValidationResult validate() {
        if (changeId == null || changeId.isBlank()) {
            return ValidationResult.fail("CHANGE_ID_EMPTY", "changeId must not be blank", "changeId");
        }
        if (taskId == null || taskId.isBlank()) {
            return ValidationResult.fail("CHANGE_TASK_ID_EMPTY", "taskId must not be blank", "taskId");
        }
        if (files == null || files.isEmpty()) {
            return ValidationResult.fail("CHANGE_FILES_EMPTY", "files must not be empty", "files");
        }
        if (rollbackPlan == null || rollbackPlan.isBlank()) {
            return ValidationResult.fail("CHANGE_ROLLBACK_EMPTY", "rollbackPlan must not be blank", "rollbackPlan");
        }
        return ValidationResult.ok();
    }
}
