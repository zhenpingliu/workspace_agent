package com.example.agentpoc.api;

public class AgentNodeStatusResponse {

    private final String key;
    private final String name;
    private final String status;
    private final String inputText;
    private final String outputText;

    public AgentNodeStatusResponse(String key, String name, String status, String inputText, String outputText) {
        this.key = key;
        this.name = name;
        this.status = status;
        this.inputText = inputText;
        this.outputText = outputText;
    }

    public String getKey() {
        return key;
    }

    public String getName() {
        return name;
    }

    public String getStatus() {
        return status;
    }

    public String getInputText() {
        return inputText;
    }

    public String getOutputText() {
        return outputText;
    }
}
