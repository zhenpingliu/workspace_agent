package com.example.agentpoc.agent.executors;

import com.example.agentpoc.agent.AgentExecutionContext;
import com.example.agentpoc.agent.AgentExecutor;
import com.example.agentpoc.agent.AgentRole;
import com.example.agentpoc.llm.LlmClient;
import org.springframework.stereotype.Component;

@Component
public class ProductAgentExecutor implements AgentExecutor {

    private final LlmClient llmClient;

    public ProductAgentExecutor(LlmClient llmClient) {
        this.llmClient = llmClient;
    }

    @Override
    public AgentRole role() {
        return AgentRole.PRODUCT;
    }

    @Override
    public String execute(AgentExecutionContext context) {
        String prompt = "将需求转为结构化说明（目标、范围、验收标准），保持简洁：" + context.getOriginalTask();
        return llmClient.generate("你是产品需求智能体。", prompt, context.getTraceId());
    }
}
