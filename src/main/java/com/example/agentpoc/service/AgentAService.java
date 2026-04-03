package com.example.agentpoc.service;

import com.example.agentpoc.comm.InMemoryEventBus;
import com.example.agentpoc.comm.TaskDecomposedEvent;
import com.example.agentpoc.comm.TaskSubmittedEvent;
import com.example.agentpoc.llm.LlmClient;
import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
public class AgentAService {

    private static final Logger log = LoggerFactory.getLogger(AgentAService.class);

    private final InMemoryEventBus eventBus;
    private final LlmClient llmClient;

    public AgentAService(InMemoryEventBus eventBus, LlmClient llmClient) {
        this.eventBus = eventBus;
        this.llmClient = llmClient;
    }

    @PostConstruct
    public void registerHandler() {
        eventBus.subscribe(TaskSubmittedEvent.class, this::onTaskSubmitted);
    }

    private void onTaskSubmitted(TaskSubmittedEvent event) {
        log.info("traceId={} agent=A start decomposition requestId={}", event.traceId(), event.requestId());
        String prompt = "请将用户任务拆解为 2-4 个可执行子步骤，使用中文，按序号输出。任务: " + event.task();
        String decomposed = llmClient.generate("你是任务拆解智能体。", prompt, event.traceId());
        eventBus.publish(new TaskDecomposedEvent(event.requestId(), event.traceId(), decomposed));
    }
}
