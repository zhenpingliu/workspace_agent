package com.example.agentpoc.agent.executors;

import com.example.agentpoc.agent.AgentExecutionContext;
import com.example.agentpoc.agent.AgentExecutor;
import com.example.agentpoc.agent.AgentRole;
import com.example.agentpoc.llm.LlmClient;
import org.springframework.stereotype.Component;

@Component
public class ArchitectureAgentExecutor implements AgentExecutor {

    private final LlmClient llmClient;

    public ArchitectureAgentExecutor(LlmClient llmClient) {
        this.llmClient = llmClient;
    }

    @Override
    public AgentRole role() {
        return AgentRole.ARCHITECTURE;
    }

    @Override
    public String execute(AgentExecutionContext context) {
        String input = context.getOutput(AgentRole.PLANNING);
        String prompt = "基于任务计划输出架构建议，包含接口与风险：\n" + input;
        return llmClient.generate("你是架构设计智能体。", prompt, context.getTraceId());
    }
}
