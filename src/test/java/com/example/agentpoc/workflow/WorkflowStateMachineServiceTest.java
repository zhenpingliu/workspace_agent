package com.example.agentpoc.workflow;

import com.example.agentpoc.domain.enums.WorkflowStage;
import org.junit.jupiter.api.Test;

import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;

class WorkflowStateMachineServiceTest {

    private final WorkflowStateMachineService stateMachineService = new WorkflowStateMachineService();

    @Test
    void shouldCompleteHappyPath() {
        String requestId = "req-happy";

        stateMachineService.start(requestId, "trace-happy");
        stateMachineService.moveToNext(requestId); // PLAN
        stateMachineService.moveToNext(requestId); // ARCH
        stateMachineService.moveToNext(requestId); // CODE
        stateMachineService.moveToNext(requestId); // TEST
        stateMachineService.moveToNext(requestId); // DEPLOY
        stateMachineService.moveToNext(requestId); // DONE

        WorkflowExecution execution = stateMachineService.get(requestId).orElseThrow();
        assertThat(execution.getCurrentStage()).isEqualTo(WorkflowStage.DONE);
        assertThat(execution.getStatus()).isEqualTo(WorkflowRunStatus.DONE);
    }

    @Test
    void shouldFallbackToFailedWhenTestStageFails() {
        String requestId = "req-fail";

        stateMachineService.start(requestId, "trace-fail");
        stateMachineService.moveToNext(requestId); // PLAN
        stateMachineService.moveToNext(requestId); // ARCH
        stateMachineService.moveToNext(requestId); // CODE
        stateMachineService.moveToNext(requestId); // TEST

        stateMachineService.markFailed(requestId, "unit tests failed");

        WorkflowExecution execution = stateMachineService.get(requestId).orElseThrow();
        assertThat(execution.getCurrentStage()).isEqualTo(WorkflowStage.FAILED);
        assertThat(execution.getStatus()).isEqualTo(WorkflowRunStatus.FAILED);
        assertThat(execution.getFailureReason()).isEqualTo("unit tests failed");
    }

    @Test
    void shouldTimeoutWhenApprovalNotProvided() throws Exception {
        String requestId = "req-approval-timeout";

        stateMachineService.start(requestId, "trace-approval");
        stateMachineService.requestApproval(requestId, Duration.ofMillis(10));

        Thread.sleep(30L);
        int timedOut = stateMachineService.markTimedOutApprovals();

        WorkflowExecution execution = stateMachineService.get(requestId).orElseThrow();
        assertThat(timedOut).isEqualTo(1);
        assertThat(execution.getCurrentStage()).isEqualTo(WorkflowStage.FAILED);
        assertThat(execution.getStatus()).isEqualTo(WorkflowRunStatus.FAILED);
        assertThat(execution.getFailureReason()).isEqualTo("Approval timed out");
    }
}
