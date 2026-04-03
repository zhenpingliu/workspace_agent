package com.example.agentpoc.service;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.core.task.TaskExecutor;
import org.springframework.stereotype.Service;

import com.example.agentpoc.agent.AgentExecutionContext;
import com.example.agentpoc.agent.AgentPipelineService;
import com.example.agentpoc.agent.AgentRole;
import com.example.agentpoc.api.AgentNodeStatusResponse;
import com.example.agentpoc.api.AgentPipelineResponse;
import com.example.agentpoc.api.RunTaskAcceptedResponse;
import com.example.agentpoc.api.RunTaskResponse;
import com.example.agentpoc.api.TaskSummaryResponse;
import com.example.agentpoc.api.WorkflowResultResponse;
import com.example.agentpoc.api.WorkflowStatusResponse;
import com.example.agentpoc.config.WorkflowProperties;
import com.example.agentpoc.domain.enums.WorkflowStage;
import com.example.agentpoc.gatekeeper.GateDecision;
import com.example.agentpoc.llm.LlmClient;
import com.example.agentpoc.repository.entity.WorkflowExecutionEntity;
import com.example.agentpoc.workflow.WorkflowExecution;
import com.example.agentpoc.workflow.WorkflowRunStatus;
import com.example.agentpoc.workflow.WorkflowStateMachineService;

@Service
public class AgentOrchestratorService {

    private static final Logger log = LoggerFactory.getLogger(AgentOrchestratorService.class);

    private final AgentPipelineService agentPipelineService;
    private final WorkflowStateMachineService workflowStateMachineService;
    private final WorkflowProperties workflowProperties;
    private final TaskExecutor workflowTaskExecutor;
    private final LlmClient llmClient;
    private final List<AgentRole> agentRoleOrder = Arrays.asList(
        AgentRole.PRODUCT,
        AgentRole.PLANNING,
        AgentRole.ARCHITECTURE,
        AgentRole.CODING,
        AgentRole.QA,
        AgentRole.GATEKEEPER,
        AgentRole.RELEASE
    );
    private final Map<String, AgentExecutionContext> executionContexts = new ConcurrentHashMap<>();
    private final Map<String, AgentExecutionContext> pendingApprovalContexts = new ConcurrentHashMap<>();
    private final Map<String, RunTaskResponse> pendingApprovalResults = new ConcurrentHashMap<>();
    private final Map<String, RunTaskResponse> completedResults = new ConcurrentHashMap<>();
    private final Map<String, String> requestKeyIndex = new ConcurrentHashMap<>();

    public AgentOrchestratorService(AgentPipelineService agentPipelineService,
                                    WorkflowStateMachineService workflowStateMachineService,
                                    WorkflowProperties workflowProperties,
                                    @Qualifier("workflowTaskExecutor") TaskExecutor workflowTaskExecutor,
                                    LlmClient llmClient) {
        this.agentPipelineService = agentPipelineService;
        this.workflowStateMachineService = workflowStateMachineService;
        this.workflowProperties = workflowProperties;
        this.workflowTaskExecutor = workflowTaskExecutor;
        this.llmClient = llmClient;
    }

    public String polishTask(String task) {
        String normalized = task == null ? "" : task.trim();
        if (normalized.isBlank()) {
            throw new IllegalArgumentException("field 'task' must not be blank");
        }

        String traceId = UUID.randomUUID().toString();
        String systemPrompt = "你是需求润色助手，擅长把含糊任务补全为可执行输入。";
        String userPrompt = "请将下面用户输入润色成更可执行版本，保留原意，使用中文，输出纯文本。"
            + " 需要包含：目标、范围、关键约束、验收标准。\n\n用户输入：\n" + normalized;

        String polished = llmClient.generate(systemPrompt, userPrompt, traceId);
        if (polished == null || polished.isBlank()) {
            return fallbackPolish(normalized);
        }

        if (polished.startsWith("[fallback]") || polished.startsWith("[mock:")) {
            return fallbackPolish(normalized);
        }

        return polished.trim();
    }

    private String fallbackPolish(String original) {
        return "目标：\n- " + original
            + "\n\n范围：\n- 明确本次要交付的功能边界\n- 明确不在本次范围内的内容"
            + "\n\n关键约束：\n- 保持现有接口兼容\n- 不影响当前已通过的测试"
            + "\n\n验收标准：\n- 功能可运行并返回预期结果\n- 关键路径无报错\n- 主要场景有可复现验证步骤";
    }

    public RunTaskResponse run(String task) {
        String requestId = UUID.randomUUID().toString();
        String traceId = UUID.randomUUID().toString();
        return executeWorkflow(requestId, traceId, task, true);
    }

    public RunTaskAcceptedResponse runAsync(String task, String requestKey) {
        if (requestKey != null && !requestKey.isBlank()) {
            Optional<WorkflowExecution> persisted = workflowStateMachineService.findByRequestKey(requestKey);
            if (persisted.isPresent()) {
                WorkflowExecution execution = persisted.get();
                return new RunTaskAcceptedResponse(
                    execution.getRequestId(),
                    execution.getTraceId(),
                    execution.getStatus().name(),
                    execution.getCreatedAt()
                );
            }

            String existingRequestId = requestKeyIndex.get(requestKey);
            if (existingRequestId != null) {
                Optional<WorkflowExecution> existing = workflowStateMachineService.get(existingRequestId);
                if (existing.isPresent()) {
                    WorkflowExecution execution = existing.get();
                    return new RunTaskAcceptedResponse(
                        execution.getRequestId(),
                        execution.getTraceId(),
                        execution.getStatus().name(),
                        execution.getCreatedAt()
                    );
                }
            }
        }

        String requestId = UUID.randomUUID().toString();
        String traceId = UUID.randomUUID().toString();

        workflowStateMachineService.start(requestId, traceId, requestKey);
        if (requestKey != null && !requestKey.isBlank()) {
            requestKeyIndex.putIfAbsent(requestKey, requestId);
        }

        workflowTaskExecutor.execute(() -> {
            try {
                executeWorkflow(requestId, traceId, task, false);
            } catch (Exception ex) {
                log.error("event=async_execution_failed traceId={} requestId={} message={}", traceId, requestId, ex.getMessage(), ex);
            }
        });

        return new RunTaskAcceptedResponse(requestId, traceId, "ACCEPTED", Instant.now());
    }

    public WorkflowStatusResponse getStatus(String requestId) {
        WorkflowExecution execution = workflowStateMachineService.get(requestId)
            .orElseThrow(() -> new IllegalArgumentException("Workflow not found: " + requestId));

        return new WorkflowStatusResponse(
            execution.getRequestId(),
            execution.getTraceId(),
            execution.getStatus().name(),
            execution.getCurrentStage().name(),
            execution.getFailureReason(),
            execution.getCreatedAt(),
            execution.getApprovalDeadline()
        );
    }

    public WorkflowResultResponse getResult(String requestId) {
        WorkflowExecution execution = workflowStateMachineService.get(requestId)
            .orElseThrow(() -> new IllegalArgumentException("Workflow not found: " + requestId));

        RunTaskResponse response = completedResults.get(requestId);
        if (response == null && execution.getStatus() == WorkflowRunStatus.BLOCKED_APPROVAL) {
            response = pendingApprovalResults.get(requestId);
        }

        if (response == null && execution.getStatus() != WorkflowRunStatus.DONE && execution.getStatus() != WorkflowRunStatus.FAILED) {
            throw new IllegalStateException("RESULT_NOT_READY");
        }

        String result;
        if (response != null) {
            result = response.getResult();
        } else {
            result = workflowStateMachineService.getResultPayload(requestId).orElse(execution.getFailureReason());
        }
        return new WorkflowResultResponse(requestId, execution.getTraceId(), execution.getStatus().name(), result);
    }

    public List<TaskSummaryResponse> listRecentTasks(int limit) {
        List<WorkflowExecutionEntity> executions = workflowStateMachineService.listRecentExecutions(limit);
        List<TaskSummaryResponse> response = new ArrayList<>();
        for (WorkflowExecutionEntity entity : executions) {
            response.add(new TaskSummaryResponse(
                entity.getRequestId(),
                entity.getTraceId(),
                entity.getStatus(),
                entity.getCurrentStage(),
                entity.getFailureReason(),
                entity.getCreatedAt()
            ));
        }
        return response;
    }

    public AgentPipelineResponse getAgentPipeline(String requestId) {
        WorkflowExecution execution = workflowStateMachineService.get(requestId)
            .orElseThrow(() -> new IllegalArgumentException("Workflow not found: " + requestId));

        AgentExecutionContext context = executionContexts.get(requestId);
        if (context == null && execution.getStatus() == WorkflowRunStatus.BLOCKED_APPROVAL) {
            context = pendingApprovalContexts.get(requestId);
        }

        List<AgentNodeStatusResponse> nodes = new ArrayList<>();
        String originalTask = context == null ? "" : nullToEmpty(context.getOriginalTask());
        nodes.add(new AgentNodeStatusResponse("REQUIREMENT", "需求提交", "COMPLETED", originalTask, originalTask));

        AgentRole currentRole = inferCurrentRole(execution);
        for (AgentRole role : agentRoleOrder) {
            String inputText = resolveAgentInput(context, role);
            String outputText = resolveAgentOutput(context, role);
            String status = resolveAgentNodeStatus(execution, role, outputText, currentRole);
            nodes.add(new AgentNodeStatusResponse(
                role.name(),
                roleDisplayName(role),
                status,
                trimLongText(inputText),
                trimLongText(outputText)
            ));
        }

        return new AgentPipelineResponse(
            execution.getRequestId(),
            execution.getTraceId(),
            execution.getStatus().name(),
            execution.getCurrentStage().name(),
            nodes
        );
    }

    private RunTaskResponse executeWorkflow(String requestId, String traceId, String task, boolean startWorkflow) {

        try {
            log.info("event=orchestration_start traceId={} requestId={}", traceId, requestId);
            if (startWorkflow) {
                log.info("event=stage_enter traceId={} requestId={} stage=REQUIREMENT", traceId, requestId);
                workflowStateMachineService.start(requestId, traceId);
                log.info("event=stage_exit traceId={} requestId={} stage=REQUIREMENT durationMs=0", traceId, requestId);
            }

            advanceStage(traceId, requestId, "PLAN");

            AgentExecutionContext context = agentPipelineService.runUntilGate(requestId, traceId, task);
            executionContexts.put(requestId, context);

            advanceStage(traceId, requestId, "ARCH");
            advanceStage(traceId, requestId, "CODE");
            advanceStage(traceId, requestId, "TEST");

            String gateDecision = context.getOutput(AgentRole.GATEKEEPER);
            if (gateDecision == null || gateDecision.startsWith("NO_GO")) {
                Object gateDecisionObject = context.getAttribute("gateDecision");
                String detailedReason = gateDecision;
                if (gateDecisionObject instanceof GateDecision) {
                    GateDecision decision = (GateDecision) gateDecisionObject;
                    detailedReason = decision.toCompactResult() + " | rules=" + decision.getHitRules() + " | suggestions=" + decision.getSuggestions();
                }
                workflowStateMachineService.markFailed(requestId, detailedReason == null ? "Gatekeeper blocked" : detailedReason);
                throw new IllegalStateException("Gatekeeper blocked deployment: " + detailedReason);
            }

            advanceStage(traceId, requestId, "DEPLOY");
            String releaseResult = agentPipelineService.runRelease(context);
            executionContexts.put(requestId, context);
            log.info("traceId={} release result: {}", traceId, releaseResult);
            RunTaskResponse finalResponse = new RunTaskResponse(requestId, traceId, releaseResult);

            if (workflowProperties.isRequireApprovalBeforeDeploy()) {
                log.info("event=stage_enter traceId={} requestId={} stage=APPROVAL", traceId, requestId);
                workflowStateMachineService.requestApproval(requestId, Duration.ofSeconds(workflowProperties.getApprovalTimeoutSeconds()));
                pendingApprovalContexts.put(requestId, context);
                pendingApprovalResults.put(requestId, finalResponse);
                log.info("event=stage_exit traceId={} requestId={} stage=APPROVAL durationMs=0 result=PENDING_APPROVAL", traceId, requestId);
                return new RunTaskResponse(requestId, traceId, "PENDING_APPROVAL");
            }

            advanceStage(traceId, requestId, "DONE");
            log.info("event=orchestration_complete traceId={} requestId={}", traceId, requestId);
            completedResults.put(requestId, finalResponse);
            workflowStateMachineService.saveResultPayload(requestId, finalResponse.getResult());
            return finalResponse;
        } catch (Exception ex) {
            pendingApprovalContexts.remove(requestId);
            pendingApprovalResults.remove(requestId);
            RunTaskResponse failedResponse = new RunTaskResponse(requestId, traceId, ex.getMessage());
            completedResults.put(requestId, failedResponse);
            workflowStateMachineService.saveResultPayload(requestId, ex.getMessage());
            workflowStateMachineService.markFailed(requestId, ex.getMessage());
            throw new IllegalStateException("Agent workflow timeout or failed: " + ex.getMessage(), ex);
        }
    }

    public RunTaskResponse approveDeployment(String requestId) {
        log.info("event=stage_enter requestId={} stage=APPROVAL_APPROVE", requestId);
        RunTaskResponse result = pendingApprovalResults.remove(requestId);
        if (result == null) {
            throw new IllegalArgumentException("No pending approval result found for requestId: " + requestId);
        }

        pendingApprovalContexts.remove(requestId);

        workflowStateMachineService.approve(requestId);
        workflowStateMachineService.moveToNext(requestId); // DONE
        log.info("event=stage_exit requestId={} stage=APPROVAL_APPROVE durationMs=0", requestId);
        return result;
    }

    private void advanceStage(String traceId, String requestId, String stageName) {
        long start = System.currentTimeMillis();
        log.info("event=stage_enter traceId={} requestId={} stage={}", traceId, requestId, stageName);
        workflowStateMachineService.moveToNext(requestId);
        log.info("event=stage_exit traceId={} requestId={} stage={} durationMs={}",
            traceId,
            requestId,
            stageName,
            System.currentTimeMillis() - start);
    }

    private AgentRole inferCurrentRole(WorkflowExecution execution) {
        if (execution.getStatus() == WorkflowRunStatus.BLOCKED_APPROVAL) {
            return AgentRole.RELEASE;
        }

        WorkflowStage stage = execution.getCurrentStage();
        if (stage == WorkflowStage.PLAN) {
            return AgentRole.PLANNING;
        }
        if (stage == WorkflowStage.ARCH) {
            return AgentRole.ARCHITECTURE;
        }
        if (stage == WorkflowStage.CODE) {
            return AgentRole.CODING;
        }
        if (stage == WorkflowStage.TEST) {
            return AgentRole.QA;
        }
        if (stage == WorkflowStage.DEPLOY || stage == WorkflowStage.DONE) {
            return AgentRole.RELEASE;
        }
        return AgentRole.PRODUCT;
    }

    private String resolveAgentNodeStatus(WorkflowExecution execution,
                                          AgentRole role,
                                          String outputText,
                                          AgentRole currentRole) {
        if (!nullToEmpty(outputText).isBlank()) {
            if (execution.getStatus() == WorkflowRunStatus.BLOCKED_APPROVAL && role == AgentRole.RELEASE) {
                return "WAITING_APPROVAL";
            }
            return "COMPLETED";
        }

        if (execution.getStatus() == WorkflowRunStatus.FAILED) {
            return role == currentRole ? "FAILED" : "PENDING";
        }
        if (execution.getStatus() == WorkflowRunStatus.DONE) {
            return "COMPLETED";
        }
        if (role == currentRole) {
            return "RUNNING";
        }
        return "PENDING";
    }

    private String resolveAgentInput(AgentExecutionContext context, AgentRole role) {
        if (context == null) {
            return "";
        }

        if (role == AgentRole.PRODUCT) {
            return nullToEmpty(context.getOriginalTask());
        }
        if (role == AgentRole.PLANNING) {
            return nullToEmpty(context.getOutput(AgentRole.PRODUCT));
        }
        if (role == AgentRole.ARCHITECTURE) {
            return nullToEmpty(context.getOutput(AgentRole.PLANNING));
        }
        if (role == AgentRole.CODING) {
            return nullToEmpty(context.getOutput(AgentRole.ARCHITECTURE));
        }
        if (role == AgentRole.QA) {
            return nullToEmpty(context.getOutput(AgentRole.CODING));
        }
        if (role == AgentRole.GATEKEEPER || role == AgentRole.RELEASE) {
            return nullToEmpty(context.getOutput(AgentRole.QA));
        }
        return "";
    }

    private String resolveAgentOutput(AgentExecutionContext context, AgentRole role) {
        if (context == null) {
            return "";
        }
        return nullToEmpty(context.getOutput(role));
    }

    private String roleDisplayName(AgentRole role) {
        if (role == AgentRole.PRODUCT) {
            return "需求澄清 Agent";
        }
        if (role == AgentRole.PLANNING) {
            return "任务拆解 Agent";
        }
        if (role == AgentRole.ARCHITECTURE) {
            return "架构设计 Agent";
        }
        if (role == AgentRole.CODING) {
            return "编码实现 Agent";
        }
        if (role == AgentRole.QA) {
            return "测试验证 Agent";
        }
        if (role == AgentRole.GATEKEEPER) {
            return "质量门禁 Agent";
        }
        if (role == AgentRole.RELEASE) {
            return "发布执行 Agent";
        }
        return role.name();
    }

    private String trimLongText(String text) {
        String normalized = nullToEmpty(text).trim();
        int max = 1500;
        if (normalized.length() <= max) {
            return normalized;
        }
        return normalized.substring(0, max) + "...";
    }

    private String nullToEmpty(String value) {
        return value == null ? "" : value;
    }
}
