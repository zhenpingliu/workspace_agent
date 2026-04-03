package com.example.agentpoc.agent;

public interface AgentExecutor {

    AgentRole role();

    String execute(AgentExecutionContext context);
}
