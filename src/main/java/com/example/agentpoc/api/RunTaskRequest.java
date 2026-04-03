package com.example.agentpoc.api;

import jakarta.validation.constraints.NotBlank;

public class RunTaskRequest {

    @NotBlank
    private String task;
    private String requestKey;

    public String getTask() {
        return task;
    }

    public void setTask(String task) {
        this.task = task;
    }

    public String getRequestKey() {
        return requestKey;
    }

    public void setRequestKey(String requestKey) {
        this.requestKey = requestKey;
    }
}
