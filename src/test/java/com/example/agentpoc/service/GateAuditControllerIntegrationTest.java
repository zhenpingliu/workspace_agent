package com.example.agentpoc.service;

import com.example.agentpoc.api.RunTaskResponse;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class GateAuditControllerIntegrationTest {

    @Autowired
    private AgentOrchestratorService orchestratorService;

    @Autowired
    private MockMvc mockMvc;

    @Test
    void shouldQueryAuditByRequestId() throws Exception {
        RunTaskResponse response = orchestratorService.run("请输出测试策略建议");

        mockMvc.perform(get("/api/agent/audit/{requestId}", response.getRequestId()))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.requestId").value(response.getRequestId()))
            .andExpect(jsonPath("$.traceId").value(response.getTraceId()));
    }
}
