package com.example.agentpoc.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "workflow")
public class WorkflowProperties {

    private boolean requireApprovalBeforeDeploy = false;
    private int approvalTimeoutSeconds = 300;

    public boolean isRequireApprovalBeforeDeploy() {
        return requireApprovalBeforeDeploy;
    }

    public void setRequireApprovalBeforeDeploy(boolean requireApprovalBeforeDeploy) {
        this.requireApprovalBeforeDeploy = requireApprovalBeforeDeploy;
    }

    public int getApprovalTimeoutSeconds() {
        return approvalTimeoutSeconds;
    }

    public void setApprovalTimeoutSeconds(int approvalTimeoutSeconds) {
        this.approvalTimeoutSeconds = approvalTimeoutSeconds;
    }
}
