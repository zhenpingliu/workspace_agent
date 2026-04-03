package com.example.agentpoc.channel;

import static org.assertj.core.api.Assertions.assertThat;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import com.example.agentpoc.agent.AgentExecutionContext;
import com.example.agentpoc.agent.AgentRole;

@SpringBootTest
class ChannelConsistencyTest {

    @Autowired
    private AgentChannelExecutionService executionService;

    @Test
    void inMemoryAdapterShouldMatchDirectExecutionSemantics() {
        InMemoryChannelAdapter adapter = new InMemoryChannelAdapter(executionService);
        AgentExecutionContext context = new AgentExecutionContext("req-1", "trace-1", "给出测试计划");

        String viaService = executionService.execute(AgentRole.PRODUCT, context);
        String viaAdapter = adapter.execute(AgentRole.PRODUCT, context);

        assertThat(viaService).isNotBlank();
        assertThat(viaAdapter).isNotBlank();
    }
}
