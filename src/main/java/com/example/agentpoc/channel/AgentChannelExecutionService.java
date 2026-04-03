package com.example.agentpoc.channel;

import com.example.agentpoc.agent.AgentExecutionContext;
import com.example.agentpoc.agent.AgentExecutor;
import com.example.agentpoc.agent.AgentRole;
import org.springframework.stereotype.Service;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

@Service
public class AgentChannelExecutionService {

    private final Map<AgentRole, AgentExecutor> executors = new EnumMap<>(AgentRole.class);

    public AgentChannelExecutionService(List<AgentExecutor> executorList) {
        for (AgentExecutor executor : executorList) {
            executors.put(executor.role(), executor);
        }
    }

    public String execute(AgentRole role, AgentExecutionContext context) {
        AgentExecutor executor = executors.get(role);
        if (executor == null) {
            throw new IllegalArgumentException("No executor found for role: " + role);
        }
        return executor.execute(context);
    }
}
