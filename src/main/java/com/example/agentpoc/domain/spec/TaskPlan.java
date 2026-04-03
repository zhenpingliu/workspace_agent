package com.example.agentpoc.domain.spec;

import com.example.agentpoc.domain.base.IdentifiedEntity;
import com.example.agentpoc.domain.spec.sub.TaskItem;
import com.example.agentpoc.domain.validation.DomainValidatable;
import com.example.agentpoc.domain.validation.ValidationResult;

import java.util.ArrayList;
import java.util.List;

public class TaskPlan extends IdentifiedEntity implements DomainValidatable {

    private String planId;
    private String requirementId;
    private List<TaskItem> tasks = new ArrayList<>();

    public String getPlanId() {
        return planId;
    }

    public void setPlanId(String planId) {
        this.planId = planId;
    }

    public String getRequirementId() {
        return requirementId;
    }

    public void setRequirementId(String requirementId) {
        this.requirementId = requirementId;
    }

    public List<TaskItem> getTasks() {
        return tasks;
    }

    public void setTasks(List<TaskItem> tasks) {
        this.tasks = tasks;
    }

    @Override
    public ValidationResult validate() {
        if (planId == null || planId.isBlank()) {
            return ValidationResult.fail("PLAN_ID_EMPTY", "planId must not be blank", "planId");
        }
        if (requirementId == null || requirementId.isBlank()) {
            return ValidationResult.fail("PLAN_REQ_ID_EMPTY", "requirementId must not be blank", "requirementId");
        }
        if (tasks == null || tasks.isEmpty()) {
            return ValidationResult.fail("PLAN_TASKS_EMPTY", "tasks must not be empty", "tasks");
        }
        return ValidationResult.ok();
    }
}
