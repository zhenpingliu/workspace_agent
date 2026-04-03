package com.example.agentpoc.channel;

import com.example.agentpoc.agent.AgentExecutionContext;
import com.example.agentpoc.agent.AgentRole;

public interface AgentChannel {

    String execute(AgentRole role, AgentExecutionContext context);
}
