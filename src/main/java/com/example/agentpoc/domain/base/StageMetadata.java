package com.example.agentpoc.domain.base;

import com.example.agentpoc.domain.enums.WorkflowStage;

import java.time.Instant;

public class StageMetadata {

    private WorkflowStage stage;
    private String version;
    private String producer;
    private Instant timestamp;

    public StageMetadata() {
    }

    public StageMetadata(WorkflowStage stage, String version, String producer, Instant timestamp) {
        this.stage = stage;
        this.version = version;
        this.producer = producer;
        this.timestamp = timestamp;
    }

    public WorkflowStage getStage() {
        return stage;
    }

    public void setStage(WorkflowStage stage) {
        this.stage = stage;
    }

    public String getVersion() {
        return version;
    }

    public void setVersion(String version) {
        this.version = version;
    }

    public String getProducer() {
        return producer;
    }

    public void setProducer(String producer) {
        this.producer = producer;
    }

    public Instant getTimestamp() {
        return timestamp;
    }

    public void setTimestamp(Instant timestamp) {
        this.timestamp = timestamp;
    }
}
