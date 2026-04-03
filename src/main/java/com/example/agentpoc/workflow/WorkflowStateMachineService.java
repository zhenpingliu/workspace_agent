package com.example.agentpoc.workflow;

import java.time.Duration;
import java.time.Instant;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.example.agentpoc.config.WorkflowPersistenceProperties;
import com.example.agentpoc.domain.enums.WorkflowStage;
import com.example.agentpoc.repository.entity.WorkflowExecutionEntity;
import com.example.agentpoc.repository.entity.WorkflowStageEventEntity;
import com.example.agentpoc.repository.mapper.WorkflowExecutionMapper;
import com.example.agentpoc.repository.mapper.WorkflowStageEventMapper;

@Service
public class WorkflowStateMachineService {

    private static final List<WorkflowStage> ORDER = Arrays.asList(
        WorkflowStage.REQUIREMENT,
        WorkflowStage.PLAN,
        WorkflowStage.ARCH,
        WorkflowStage.CODE,
        WorkflowStage.TEST,
        WorkflowStage.DEPLOY,
        WorkflowStage.DONE
    );

    private final Map<String, WorkflowExecution> executions = new ConcurrentHashMap<>();
    private final WorkflowPersistenceProperties persistenceProperties;
    private final ObjectProvider<WorkflowExecutionMapper> executionMapperProvider;
    private final ObjectProvider<WorkflowStageEventMapper> stageEventMapperProvider;

    public WorkflowStateMachineService() {
        this.persistenceProperties = null;
        this.executionMapperProvider = null;
        this.stageEventMapperProvider = null;
    }

    @Autowired
    public WorkflowStateMachineService(WorkflowPersistenceProperties persistenceProperties,
                                       ObjectProvider<WorkflowExecutionMapper> executionMapperProvider,
                                       ObjectProvider<WorkflowStageEventMapper> stageEventMapperProvider) {
        this.persistenceProperties = persistenceProperties;
        this.executionMapperProvider = executionMapperProvider;
        this.stageEventMapperProvider = stageEventMapperProvider;
    }

    public WorkflowExecution start(String requestId, String traceId) {
        return start(requestId, traceId, null);
    }

    public WorkflowExecution start(String requestId, String traceId, String requestKey) {
        WorkflowExecution execution = new WorkflowExecution(requestId, traceId, WorkflowStage.REQUIREMENT, WorkflowRunStatus.RUNNING);
        if (usePersistence()) {
            Instant now = Instant.now();
            WorkflowExecutionEntity entity = toEntity(execution);
            entity.setRequestKey(requestKey);
            entity.setCreatedAt(now);
            entity.setStartedAt(now);
            entity.setUpdatedAt(now);
            entity.setVersion(0);
            executionMapperProvider.getObject().insert(entity);
            insertStageEvent(requestId, traceId, "START", WorkflowStage.REQUIREMENT, WorkflowRunStatus.RUNNING, null);
        }
        executions.put(requestId, execution);
        return execution;
    }

    public Optional<WorkflowExecution> get(String requestId) {
        if (usePersistence()) {
            WorkflowExecutionEntity entity = executionMapperProvider.getObject().findByRequestId(requestId);
            if (entity == null) {
                return Optional.empty();
            }
            WorkflowExecution execution = toDomain(entity);
            executions.put(requestId, execution);
            return Optional.of(execution);
        }
        return Optional.ofNullable(executions.get(requestId));
    }

    public Optional<WorkflowExecution> findByRequestKey(String requestKey) {
        if (requestKey == null || requestKey.isBlank()) {
            return Optional.empty();
        }
        if (!usePersistence()) {
            return Optional.empty();
        }

        WorkflowExecutionEntity entity = executionMapperProvider.getObject().findByRequestKey(requestKey);
        if (entity == null) {
            return Optional.empty();
        }

        WorkflowExecution execution = toDomain(entity);
        executions.put(execution.getRequestId(), execution);
        return Optional.of(execution);
    }

    public List<WorkflowExecutionEntity> listRecentExecutions(int limit) {
        int safeLimit = Math.max(1, Math.min(limit, 500));
        if (usePersistence()) {
            return executionMapperProvider.getObject().listRecent(safeLimit);
        }

        return executions.values().stream()
            .limit(safeLimit)
            .map(this::toEntitySnapshot)
            .collect(Collectors.toList());
    }

    public void saveResultPayload(String requestId, String resultPayload) {
        if (!usePersistence()) {
            return;
        }
        executionMapperProvider.getObject().updateResultPayload(requestId, resultPayload, Instant.now());
    }

    public Optional<String> getResultPayload(String requestId) {
        if (!usePersistence()) {
            return Optional.empty();
        }
        WorkflowExecutionEntity entity = executionMapperProvider.getObject().findByRequestId(requestId);
        if (entity == null) {
            return Optional.empty();
        }
        return Optional.ofNullable(entity.getResultPayload());
    }

    public WorkflowExecution moveToNext(String requestId) {
        WorkflowExecution execution = requireRunning(requestId);
        int index = ORDER.indexOf(execution.getCurrentStage());
        if (index < 0 || index == ORDER.size() - 1) {
            return execution;
        }

        WorkflowStage next = ORDER.get(index + 1);
        execution.setCurrentStage(next);
        if (next == WorkflowStage.DONE) {
            execution.setStatus(WorkflowRunStatus.DONE);
        }
        persistUpdate(execution);
        insertStageEvent(execution.getRequestId(), execution.getTraceId(), "MOVE_NEXT", next, execution.getStatus(), null);
        return execution;
    }

    public WorkflowExecution markFailed(String requestId, String reason) {
        WorkflowExecution execution = get(requestId).orElse(null);
        if (execution == null) {
            throw new IllegalArgumentException("Workflow not found: " + requestId);
        }
        execution.setStatus(WorkflowRunStatus.FAILED);
        execution.setCurrentStage(WorkflowStage.FAILED);
        execution.setFailureReason(reason);
        execution.setApprovalDeadline(null);
        persistUpdate(execution);
        insertStageEvent(execution.getRequestId(), execution.getTraceId(), "FAILED", WorkflowStage.FAILED, WorkflowRunStatus.FAILED, reason);
        return execution;
    }

    public WorkflowExecution requestApproval(String requestId, Duration timeout) {
        WorkflowExecution execution = requireRunning(requestId);
        execution.setStatus(WorkflowRunStatus.BLOCKED_APPROVAL);
        execution.setApprovalDeadline(Instant.now().plus(timeout));
        persistUpdate(execution);
        insertStageEvent(execution.getRequestId(), execution.getTraceId(), "WAIT_APPROVAL", execution.getCurrentStage(), execution.getStatus(), null);
        return execution;
    }

    public WorkflowExecution approve(String requestId) {
        WorkflowExecution execution = get(requestId).orElse(null);
        if (execution == null) {
            throw new IllegalArgumentException("Workflow not found: " + requestId);
        }
        if (execution.getStatus() != WorkflowRunStatus.BLOCKED_APPROVAL) {
            throw new IllegalStateException("Workflow is not waiting for approval: " + requestId);
        }
        if (execution.getApprovalDeadline() != null && Instant.now().isAfter(execution.getApprovalDeadline())) {
            return markFailed(requestId, "Approval timed out");
        }

        execution.setStatus(WorkflowRunStatus.RUNNING);
        execution.setApprovalDeadline(null);
        persistUpdate(execution);
        insertStageEvent(execution.getRequestId(), execution.getTraceId(), "APPROVED", execution.getCurrentStage(), execution.getStatus(), null);
        return execution;
    }

    public int markTimedOutApprovals() {
        int count = 0;
        Instant now = Instant.now();
        for (WorkflowExecution execution : executions.values()) {
            if (execution.getStatus() == WorkflowRunStatus.BLOCKED_APPROVAL
                && execution.getApprovalDeadline() != null
                && now.isAfter(execution.getApprovalDeadline())) {
                markFailed(execution.getRequestId(), "Approval timed out");
                count++;
            }
        }
        return count;
    }

    private WorkflowExecution requireRunning(String requestId) {
        WorkflowExecution execution = get(requestId).orElse(null);
        if (execution == null) {
            throw new IllegalArgumentException("Workflow not found: " + requestId);
        }
        if (execution.getStatus() != WorkflowRunStatus.RUNNING) {
            throw new IllegalStateException("Workflow is not running: " + requestId);
        }
        return execution;
    }

    private boolean usePersistence() {
        return persistenceProperties != null
            && persistenceProperties.isEnabled()
            && executionMapperProvider != null
            && executionMapperProvider.getIfAvailable() != null;
    }

    private void persistUpdate(WorkflowExecution execution) {
        if (!usePersistence()) {
            return;
        }

        WorkflowExecutionMapper mapper = executionMapperProvider.getObject();
        WorkflowExecutionEntity current = mapper.findByRequestId(execution.getRequestId());
        if (current == null) {
            return;
        }
        WorkflowExecutionEntity update = toEntity(execution);
        update.setVersion(current.getVersion());
        update.setCreatedAt(current.getCreatedAt());
        update.setStartedAt(current.getStartedAt());
        update.setUpdatedAt(Instant.now());
        if (execution.getStatus() == WorkflowRunStatus.DONE || execution.getStatus() == WorkflowRunStatus.FAILED) {
            update.setEndedAt(Instant.now());
        } else {
            update.setEndedAt(current.getEndedAt());
        }
        mapper.updateStatusWithVersion(update);
    }

    private void insertStageEvent(String requestId,
                                  String traceId,
                                  String eventType,
                                  WorkflowStage stage,
                                  WorkflowRunStatus status,
                                  String errorMessage) {
        if (!usePersistence() || stageEventMapperProvider == null || stageEventMapperProvider.getIfAvailable() == null) {
            return;
        }

        WorkflowStageEventEntity event = new WorkflowStageEventEntity();
        event.setRequestId(requestId);
        event.setTraceId(traceId);
        event.setEventType(eventType);
        event.setStage(stage.name());
        event.setAttempt(1);
        event.setStatus(status == null ? null : status.name());
        event.setErrorMessage(errorMessage);
        event.setEventTime(Instant.now());
        stageEventMapperProvider.getObject().insertEvent(event);
    }

    private WorkflowExecutionEntity toEntity(WorkflowExecution execution) {
        WorkflowExecutionEntity entity = new WorkflowExecutionEntity();
        entity.setRequestId(execution.getRequestId());
        entity.setTraceId(execution.getTraceId());
        entity.setCurrentStage(execution.getCurrentStage().name());
        entity.setStatus(execution.getStatus().name());
        entity.setFailureReason(execution.getFailureReason());
        entity.setApprovalDeadline(execution.getApprovalDeadline());
        return entity;
    }

    private WorkflowExecutionEntity toEntitySnapshot(WorkflowExecution execution) {
        WorkflowExecutionEntity entity = toEntity(execution);
        Instant now = Instant.now();
        entity.setCreatedAt(now);
        entity.setUpdatedAt(now);
        return entity;
    }

    private WorkflowExecution toDomain(WorkflowExecutionEntity entity) {
        WorkflowExecution execution = new WorkflowExecution(
            entity.getRequestId(),
            entity.getTraceId(),
            WorkflowStage.valueOf(entity.getCurrentStage()),
            WorkflowRunStatus.valueOf(entity.getStatus())
        );
        execution.setFailureReason(entity.getFailureReason());
        execution.setApprovalDeadline(entity.getApprovalDeadline());
        return execution;
    }
}
