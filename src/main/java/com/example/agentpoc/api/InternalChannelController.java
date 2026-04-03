package com.example.agentpoc.api;

import com.example.agentpoc.channel.AgentChannelExecutionService;
import com.example.agentpoc.channel.AgentChannelRequest;
import com.example.agentpoc.channel.AgentChannelResponse;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/internal/channel")
public class InternalChannelController {

    private final AgentChannelExecutionService executionService;

    public InternalChannelController(AgentChannelExecutionService executionService) {
        this.executionService = executionService;
    }

    @PostMapping("/execute")
    public ResponseEntity<AgentChannelResponse> execute(@RequestBody AgentChannelRequest request) {
        String result = executionService.execute(request.getRole(), request.getContext());
        return ResponseEntity.ok(new AgentChannelResponse(result));
    }
}
