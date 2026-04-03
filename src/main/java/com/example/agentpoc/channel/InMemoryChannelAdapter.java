package com.example.agentpoc.channel;

import com.example.agentpoc.agent.AgentExecutionContext;
import com.example.agentpoc.agent.AgentRole;
import org.springframework.stereotype.Component;

@Component
public class InMemoryChannelAdapter {

    private final AgentChannelExecutionService executionService;

    public InMemoryChannelAdapter(AgentChannelExecutionService executionService) {
        this.executionService = executionService;
    }

    public String execute(AgentRole role, AgentExecutionContext context) {
        return executionService.execute(role, context);
    }
}
