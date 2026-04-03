package com.example.agentpoc.channel;

import com.example.agentpoc.agent.AgentExecutionContext;
import com.example.agentpoc.agent.AgentRole;

public class AgentChannelRequest {

    private AgentRole role;
    private AgentExecutionContext context;

    public AgentRole getRole() {
        return role;
    }

    public void setRole(AgentRole role) {
        this.role = role;
    }

    public AgentExecutionContext getContext() {
        return context;
    }

    public void setContext(AgentExecutionContext context) {
        this.context = context;
    }
}
