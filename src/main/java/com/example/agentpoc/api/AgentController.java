package com.example.agentpoc.api;

import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.example.agentpoc.service.AgentOrchestratorService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

@RestController
@RequestMapping("/api/agent")
public class AgentController {

    private final AgentOrchestratorService orchestratorService;
    private final ObjectMapper objectMapper;

    public AgentController(AgentOrchestratorService orchestratorService, ObjectMapper objectMapper) {
        this.orchestratorService = orchestratorService;
        this.objectMapper = objectMapper;
    }

    @PostMapping(value = "/run", produces = "application/json;charset=UTF-8")
    public ResponseEntity<RunTaskResponse> run(@RequestBody byte[] rawBody) {
        RunTaskRequest request = parseRequest(rawBody);
        if (request.getTask() == null || request.getTask().isBlank()) {
            throw new IllegalArgumentException("field 'task' must not be blank");
        }
        RunTaskResponse response = orchestratorService.run(request.getTask().trim());
        return ResponseEntity.status(HttpStatus.OK).body(response);
    }

    @PostMapping(value = "/run-async", produces = "application/json;charset=UTF-8")
    public ResponseEntity<RunTaskAcceptedResponse> runAsync(@RequestBody byte[] rawBody) {
        RunTaskRequest request = parseRequest(rawBody);
        if (request.getTask() == null || request.getTask().isBlank()) {
            throw new IllegalArgumentException("field 'task' must not be blank");
        }

        RunTaskAcceptedResponse response = orchestratorService.runAsync(request.getTask().trim(), request.getRequestKey());
        return ResponseEntity.status(HttpStatus.ACCEPTED).body(response);
    }

    @PostMapping(value = "/polish", produces = "application/json;charset=UTF-8")
    public ResponseEntity<Map<String, String>> polish(@RequestBody byte[] rawBody) {
        RunTaskRequest request = parseRequest(rawBody);
        if (request.getTask() == null || request.getTask().isBlank()) {
            throw new IllegalArgumentException("field 'task' must not be blank");
        }

        String polished = orchestratorService.polishTask(request.getTask().trim());
        return ResponseEntity.ok(Map.of("task", polished));
    }

    @GetMapping(value = "/status/{requestId}", produces = "application/json;charset=UTF-8")
    public ResponseEntity<WorkflowStatusResponse> getStatus(@PathVariable("requestId") String requestId) {
        WorkflowStatusResponse response = orchestratorService.getStatus(requestId);
        return ResponseEntity.ok(response);
    }

    @GetMapping(value = "/result/{requestId}", produces = "application/json;charset=UTF-8")
    public ResponseEntity<WorkflowResultResponse> getResult(@PathVariable("requestId") String requestId) {
        WorkflowResultResponse response = orchestratorService.getResult(requestId);
        return ResponseEntity.ok(response);
    }

    @GetMapping(value = "/pipeline/{requestId}", produces = "application/json;charset=UTF-8")
    public ResponseEntity<AgentPipelineResponse> getPipeline(@PathVariable("requestId") String requestId) {
        AgentPipelineResponse response = orchestratorService.getAgentPipeline(requestId);
        return ResponseEntity.ok(response);
    }

    @GetMapping(value = "/tasks", produces = "application/json;charset=UTF-8")
    public ResponseEntity<List<TaskSummaryResponse>> listTasks() {
        List<TaskSummaryResponse> response = orchestratorService.listRecentTasks(300);
        return ResponseEntity.ok(response);
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<Map<String, String>> handleBadRequest(IllegalArgumentException ex) {
        return ResponseEntity.badRequest().body(Map.of("error", ex.getMessage()));
    }

    @ExceptionHandler(IllegalStateException.class)
    public ResponseEntity<Map<String, String>> handleConflict(IllegalStateException ex) {
        return ResponseEntity.status(HttpStatus.CONFLICT).body(Map.of("error", ex.getMessage()));
    }

    private RunTaskRequest parseRequest(byte[] rawBody) {
        if (rawBody == null || rawBody.length == 0) {
            throw new IllegalArgumentException("request body must not be empty");
        }

        try {
            JsonNode node = objectMapper.readTree(rawBody);
            return toRequest(node);
        } catch (Exception ignored) {
            // Windows shell sometimes sends non-UTF8 JSON; fallback for local dev.
            try {
                String gbText = new String(rawBody, Charset.forName("GB18030"));
                JsonNode node = objectMapper.readTree(gbText.getBytes(StandardCharsets.UTF_8));
                return toRequest(node);
            } catch (Exception ex) {
                throw new IllegalArgumentException("invalid JSON payload or unsupported encoding; use UTF-8 JSON", ex);
            }
        }
    }

    private RunTaskRequest toRequest(JsonNode node) {
        RunTaskRequest request = new RunTaskRequest();
        request.setTask(node.path("task").asText(""));
        String requestKey = node.path("requestKey").asText("");
        request.setRequestKey(requestKey.isBlank() ? null : requestKey.trim());
        return request;
    }
}
