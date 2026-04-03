package com.example.agentpoc.domain.spec.sub;

import com.example.agentpoc.domain.enums.RiskLevel;

import java.util.ArrayList;
import java.util.List;

public class TaskItem {

    private String taskId;
    private String title;
    private String ownerAgent;
    private List<String> dependsOn = new ArrayList<>();
    private String estimate;
    private RiskLevel risk;
    private List<String> definitionOfDone = new ArrayList<>();

    public String getTaskId() {
        return taskId;
    }

    public void setTaskId(String taskId) {
        this.taskId = taskId;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getOwnerAgent() {
        return ownerAgent;
    }

    public void setOwnerAgent(String ownerAgent) {
        this.ownerAgent = ownerAgent;
    }

    public List<String> getDependsOn() {
        return dependsOn;
    }

    public void setDependsOn(List<String> dependsOn) {
        this.dependsOn = dependsOn;
    }

    public String getEstimate() {
        return estimate;
    }

    public void setEstimate(String estimate) {
        this.estimate = estimate;
    }

    public RiskLevel getRisk() {
        return risk;
    }

    public void setRisk(RiskLevel risk) {
        this.risk = risk;
    }

    public List<String> getDefinitionOfDone() {
        return definitionOfDone;
    }

    public void setDefinitionOfDone(List<String> definitionOfDone) {
        this.definitionOfDone = definitionOfDone;
    }
}
