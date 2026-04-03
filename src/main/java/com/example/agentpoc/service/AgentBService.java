package com.example.agentpoc.service;

import com.example.agentpoc.comm.InMemoryEventBus;
import com.example.agentpoc.comm.TaskCompletedEvent;
import com.example.agentpoc.comm.TaskDecomposedEvent;
import com.example.agentpoc.llm.LlmClient;
import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
public class AgentBService {

    private static final Logger log = LoggerFactory.getLogger(AgentBService.class);

    private final InMemoryEventBus eventBus;
    private final LlmClient llmClient;

    public AgentBService(InMemoryEventBus eventBus, LlmClient llmClient) {
        this.eventBus = eventBus;
        this.llmClient = llmClient;
    }

    @PostConstruct
    public void registerHandler() {
        eventBus.subscribe(TaskDecomposedEvent.class, this::onTaskDecomposed);
    }

    private void onTaskDecomposed(TaskDecomposedEvent event) {
        log.info("traceId={} agent=B start execution requestId={}", event.traceId(), event.requestId());
        String prompt = "基于以下步骤，输出一份简洁执行方案（包含风险与下一步建议）:\n" + event.decomposedTask();
        String result = llmClient.generate("你是执行与汇总智能体。", prompt, event.traceId());
        eventBus.publish(new TaskCompletedEvent(event.requestId(), event.traceId(), result));
    }
}
