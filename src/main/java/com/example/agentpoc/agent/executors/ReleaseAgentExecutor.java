package com.example.agentpoc.agent.executors;

import com.example.agentpoc.agent.AgentExecutionContext;
import com.example.agentpoc.agent.AgentExecutor;
import com.example.agentpoc.agent.AgentRole;
import com.example.agentpoc.llm.LlmClient;
import org.springframework.stereotype.Component;

@Component
public class ReleaseAgentExecutor implements AgentExecutor {

    private final LlmClient llmClient;

    public ReleaseAgentExecutor(LlmClient llmClient) {
        this.llmClient = llmClient;
    }

    @Override
    public AgentRole role() {
        return AgentRole.RELEASE;
    }

    @Override
    public String execute(AgentExecutionContext context) {
        String input = context.getOutput(AgentRole.QA);
        String prompt = "生成发布与回滚建议，包含发布步骤、健康检查、回滚策略：\n" + input;
        return llmClient.generate("你是发布智能体。", prompt, context.getTraceId());
    }
}
