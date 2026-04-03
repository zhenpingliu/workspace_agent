package com.example.agentpoc.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "coding-agent")
public class CodingAgentProperties {

    public enum Mode {
        LLM,
        VSCODE_COMMAND
    }

    private Mode mode = Mode.LLM;
    private String workspacePath = ".";
    private String command = "";
    private int commandTimeoutSeconds = 180;
    private String verifyCommand = "mvn -q -DskipTests compile";
    private int verifyTimeoutSeconds = 180;

    public Mode getMode() {
        return mode;
    }

    public void setMode(Mode mode) {
        this.mode = mode;
    }

    public String getWorkspacePath() {
        return workspacePath;
    }

    public void setWorkspacePath(String workspacePath) {
        this.workspacePath = workspacePath;
    }

    public String getCommand() {
        return command;
    }

    public void setCommand(String command) {
        this.command = command;
    }

    public int getCommandTimeoutSeconds() {
        return commandTimeoutSeconds;
    }

    public void setCommandTimeoutSeconds(int commandTimeoutSeconds) {
        this.commandTimeoutSeconds = commandTimeoutSeconds;
    }

    public String getVerifyCommand() {
        return verifyCommand;
    }

    public void setVerifyCommand(String verifyCommand) {
        this.verifyCommand = verifyCommand;
    }

    public int getVerifyTimeoutSeconds() {
        return verifyTimeoutSeconds;
    }

    public void setVerifyTimeoutSeconds(int verifyTimeoutSeconds) {
        this.verifyTimeoutSeconds = verifyTimeoutSeconds;
    }
}