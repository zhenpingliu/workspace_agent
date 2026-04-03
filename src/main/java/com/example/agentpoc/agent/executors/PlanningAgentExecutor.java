package com.example.agentpoc.agent.executors;

import com.example.agentpoc.agent.AgentExecutionContext;
import com.example.agentpoc.agent.AgentExecutor;
import com.example.agentpoc.agent.AgentRole;
import com.example.agentpoc.llm.LlmClient;
import org.springframework.stereotype.Component;

@Component
public class PlanningAgentExecutor implements AgentExecutor {

    private final LlmClient llmClient;

    public PlanningAgentExecutor(LlmClient llmClient) {
        this.llmClient = llmClient;
    }

    @Override
    public AgentRole role() {
        return AgentRole.PLANNING;
    }

    @Override
    public String execute(AgentExecutionContext context) {
        String input = context.getOutput(AgentRole.PRODUCT);
        String prompt = "基于需求说明拆解任务，输出 3-5 步执行计划：\n" + input;
        return llmClient.generate("你是任务拆解智能体。", prompt, context.getTraceId());
    }
}
