package com.example.agentpoc.agent;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class AgentExecutionContext {

    private String requestId;
    private String traceId;
    private String originalTask;
    private Map<AgentRole, String> outputs = new LinkedHashMap<>();
    private Map<String, Object> attributes = new ConcurrentHashMap<>();

    public AgentExecutionContext() {
    }

    public AgentExecutionContext(String requestId, String traceId, String originalTask) {
        this.requestId = requestId;
        this.traceId = traceId;
        this.originalTask = originalTask;
    }

    public String getRequestId() {
        return requestId;
    }

    public void setRequestId(String requestId) {
        this.requestId = requestId;
    }

    public String getTraceId() {
        return traceId;
    }

    public void setTraceId(String traceId) {
        this.traceId = traceId;
    }

    public String getOriginalTask() {
        return originalTask;
    }

    public void setOriginalTask(String originalTask) {
        this.originalTask = originalTask;
    }

    public Map<AgentRole, String> getOutputs() {
        return outputs;
    }

    public void setOutputs(Map<AgentRole, String> outputs) {
        this.outputs = outputs;
    }

    public void putOutput(AgentRole role, String output) {
        outputs.put(role, output);
    }

    public String getOutput(AgentRole role) {
        return outputs.get(role);
    }

    public Map<String, Object> getAttributes() {
        return attributes;
    }

    public void setAttributes(Map<String, Object> attributes) {
        this.attributes = attributes;
    }

    public void putAttribute(String key, Object value) {
        attributes.put(key, value);
    }

    public Object getAttribute(String key) {
        return attributes.get(key);
    }
}
