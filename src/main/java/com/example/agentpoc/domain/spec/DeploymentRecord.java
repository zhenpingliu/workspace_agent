package com.example.agentpoc.domain.spec;

import com.example.agentpoc.domain.base.IdentifiedEntity;
import com.example.agentpoc.domain.enums.DeploymentEnvironment;
import com.example.agentpoc.domain.enums.DeploymentStrategy;
import com.example.agentpoc.domain.spec.sub.DeploymentHealth;
import com.example.agentpoc.domain.validation.DomainValidatable;
import com.example.agentpoc.domain.validation.ValidationResult;

public class DeploymentRecord extends IdentifiedEntity implements DomainValidatable {

    private String deployId;
    private String changeId;
    private DeploymentEnvironment environment;
    private DeploymentStrategy strategy;
    private boolean approvalRequired;
    private DeploymentHealth health;
    private boolean rollbackExecuted;
    private String status;

    public String getDeployId() {
        return deployId;
    }

    public void setDeployId(String deployId) {
        this.deployId = deployId;
    }

    public String getChangeId() {
        return changeId;
    }

    public void setChangeId(String changeId) {
        this.changeId = changeId;
    }

    public DeploymentEnvironment getEnvironment() {
        return environment;
    }

    public void setEnvironment(DeploymentEnvironment environment) {
        this.environment = environment;
    }

    public DeploymentStrategy getStrategy() {
        return strategy;
    }

    public void setStrategy(DeploymentStrategy strategy) {
        this.strategy = strategy;
    }

    public boolean isApprovalRequired() {
        return approvalRequired;
    }

    public void setApprovalRequired(boolean approvalRequired) {
        this.approvalRequired = approvalRequired;
    }

    public DeploymentHealth getHealth() {
        return health;
    }

    public void setHealth(DeploymentHealth health) {
        this.health = health;
    }

    public boolean isRollbackExecuted() {
        return rollbackExecuted;
    }

    public void setRollbackExecuted(boolean rollbackExecuted) {
        this.rollbackExecuted = rollbackExecuted;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    @Override
    public ValidationResult validate() {
        if (deployId == null || deployId.isBlank()) {
            return ValidationResult.fail("DEPLOY_ID_EMPTY", "deployId must not be blank", "deployId");
        }
        if (changeId == null || changeId.isBlank()) {
            return ValidationResult.fail("DEPLOY_CHANGE_ID_EMPTY", "changeId must not be blank", "changeId");
        }
        if (environment == null) {
            return ValidationResult.fail("DEPLOY_ENV_EMPTY", "environment must not be null", "environment");
        }
        if (strategy == null) {
            return ValidationResult.fail("DEPLOY_STRATEGY_EMPTY", "strategy must not be null", "strategy");
        }
        if (status == null || status.isBlank()) {
            return ValidationResult.fail("DEPLOY_STATUS_EMPTY", "status must not be blank", "status");
        }
        return ValidationResult.ok();
    }
}
