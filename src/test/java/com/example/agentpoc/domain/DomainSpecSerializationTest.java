package com.example.agentpoc.domain;

import com.example.agentpoc.domain.base.StageMetadata;
import com.example.agentpoc.domain.base.TraceContext;
import com.example.agentpoc.domain.enums.DeploymentEnvironment;
import com.example.agentpoc.domain.enums.DeploymentStrategy;
import com.example.agentpoc.domain.enums.RiskLevel;
import com.example.agentpoc.domain.enums.TestStatus;
import com.example.agentpoc.domain.enums.WorkflowStage;
import com.example.agentpoc.domain.spec.ArchitectureSpec;
import com.example.agentpoc.domain.spec.CodeChangeSet;
import com.example.agentpoc.domain.spec.DeploymentRecord;
import com.example.agentpoc.domain.spec.RequirementSpec;
import com.example.agentpoc.domain.spec.TaskPlan;
import com.example.agentpoc.domain.spec.TestReport;
import com.example.agentpoc.domain.spec.sub.AdrDecision;
import com.example.agentpoc.domain.spec.sub.DeploymentHealth;
import com.example.agentpoc.domain.spec.sub.IntegrationTestSummary;
import com.example.agentpoc.domain.spec.sub.InterfaceContract;
import com.example.agentpoc.domain.spec.sub.NfrSpec;
import com.example.agentpoc.domain.spec.sub.TaskItem;
import com.example.agentpoc.domain.spec.sub.UnitTestSummary;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class DomainSpecSerializationTest {

    private final ObjectMapper objectMapper = new ObjectMapper().findAndRegisterModules();

    @Test
    void requirementSpecShouldSerializeAndDeserialize() throws Exception {
        RequirementSpec spec = new RequirementSpec();
        applyBase(spec, "req-1", WorkflowStage.REQUIREMENT);
        spec.setTitle("Build software factory");
        spec.setBusinessGoal("Reduce lead time");
        spec.setScope(List.of("automation", "quality gate"));
        spec.setOutOfScope(List.of("full auto prod release"));
        NfrSpec nfrSpec = new NfrSpec();
        nfrSpec.setLatencyMs(2000);
        nfrSpec.setAvailability("99.9%");
        nfrSpec.setSecurityLevel("high");
        spec.setNfr(nfrSpec);
        spec.setAcceptanceCriteria(List.of("pipeline success", "traceability"));
        spec.setPriority(RiskLevel.MEDIUM);

        String json = objectMapper.writeValueAsString(spec);
        RequirementSpec parsed = objectMapper.readValue(json, RequirementSpec.class);

        assertThat(parsed.getTitle()).isEqualTo(spec.getTitle());
        assertThat(parsed.getTraceContext().getTraceId()).isEqualTo("trace-123");
        assertThat(parsed.getSchemaVersion()).isEqualTo("v1");
        assertThat(parsed.validate().isValid()).isTrue();
    }

    @Test
    void taskPlanShouldSerializeAndDeserialize() throws Exception {
        TaskPlan plan = new TaskPlan();
        applyBase(plan, "plan-1", WorkflowStage.PLAN);
        plan.setPlanId("plan-1");
        plan.setRequirementId("req-1");
        TaskItem task = new TaskItem();
        task.setTaskId("task-1");
        task.setTitle("Define schema");
        task.setOwnerAgent("PlanningAgent");
        task.setDependsOn(List.of());
        task.setRisk(RiskLevel.LOW);
        task.setDefinitionOfDone(List.of("schema reviewed"));
        plan.setTasks(List.of(task));

        String json = objectMapper.writeValueAsString(plan);
        TaskPlan parsed = objectMapper.readValue(json, TaskPlan.class);

        assertThat(parsed.getTasks()).hasSize(1);
        assertThat(parsed.getTraceContext().getRequirementId()).isEqualTo("req-1");
        assertThat(parsed.validate().isValid()).isTrue();
    }

    @Test
    void architectureSpecShouldSerializeAndDeserialize() throws Exception {
        ArchitectureSpec spec = new ArchitectureSpec();
        applyBase(spec, "arch-1", WorkflowStage.ARCH);
        spec.setArchitectureId("arch-1");
        spec.setRequirementId("req-1");
        AdrDecision adr = new AdrDecision();
        adr.setDecision("Use event bus first");
        adr.setOptions(List.of("event bus", "rest"));
        adr.setRationale("fast iteration");
        spec.setAdr(List.of(adr));
        InterfaceContract contract = new InterfaceContract();
        contract.setName("agent-run");
        contract.setProtocol("REST");
        contract.setSchemaRef("schemas/requirement.json");
        spec.setInterfaces(List.of(contract));
        spec.setDataModel(List.of("RequirementSpec", "TaskPlan"));

        String json = objectMapper.writeValueAsString(spec);
        ArchitectureSpec parsed = objectMapper.readValue(json, ArchitectureSpec.class);

        assertThat(parsed.getInterfaces()).hasSize(1);
        assertThat(parsed.validate().isValid()).isTrue();
    }

    @Test
    void codeChangeSetShouldSerializeAndDeserialize() throws Exception {
        CodeChangeSet changeSet = new CodeChangeSet();
        applyBase(changeSet, "chg-1", WorkflowStage.CODE);
        changeSet.setChangeId("chg-1");
        changeSet.setTaskId("task-1");
        changeSet.setFiles(List.of("src/main/A.java"));
        changeSet.setTestsAdded(List.of("AServiceTest"));
        changeSet.setRiskLevel(RiskLevel.MEDIUM);
        changeSet.setRollbackPlan("git revert commit");

        String json = objectMapper.writeValueAsString(changeSet);
        CodeChangeSet parsed = objectMapper.readValue(json, CodeChangeSet.class);

        assertThat(parsed.getFiles()).containsExactly("src/main/A.java");
        assertThat(parsed.validate().isValid()).isTrue();
    }

    @Test
    void testReportShouldSerializeAndDeserialize() throws Exception {
        TestReport report = new TestReport();
        applyBase(report, "rep-1", WorkflowStage.TEST);
        report.setReportId("rep-1");
        report.setChangeId("chg-1");
        UnitTestSummary unit = new UnitTestSummary();
        unit.setPassed(10);
        unit.setFailed(0);
        unit.setCoverage(81.5);
        report.setUnit(unit);
        IntegrationTestSummary integration = new IntegrationTestSummary();
        integration.setPassed(3);
        integration.setFailed(0);
        report.setIntegration(integration);
        report.setSecurityFindings(List.of());
        report.setStatus(TestStatus.PASS);

        String json = objectMapper.writeValueAsString(report);
        TestReport parsed = objectMapper.readValue(json, TestReport.class);

        assertThat(parsed.getStatus()).isEqualTo(TestStatus.PASS);
        assertThat(parsed.validate().isValid()).isTrue();
    }

    @Test
    void deploymentRecordShouldSerializeAndDeserialize() throws Exception {
        DeploymentRecord record = new DeploymentRecord();
        applyBase(record, "dep-1", WorkflowStage.DEPLOY);
        record.setDeployId("dep-1");
        record.setChangeId("chg-1");
        record.setEnvironment(DeploymentEnvironment.DEV);
        record.setStrategy(DeploymentStrategy.ROLLING);
        record.setApprovalRequired(false);
        DeploymentHealth health = new DeploymentHealth();
        health.setStatus("UP");
        health.setDetails("all checks passed");
        record.setHealth(health);
        record.setRollbackExecuted(false);
        record.setStatus("SUCCESS");

        String json = objectMapper.writeValueAsString(record);
        DeploymentRecord parsed = objectMapper.readValue(json, DeploymentRecord.class);

        assertThat(parsed.getEnvironment()).isEqualTo(DeploymentEnvironment.DEV);
        assertThat(parsed.validate().isValid()).isTrue();
    }

    private void applyBase(com.example.agentpoc.domain.base.IdentifiedEntity entity, String id, WorkflowStage stage) {
        entity.setId(id);
        entity.setSchemaVersion("v1");
        entity.setTraceContext(new TraceContext("req-1", "trace-123", Instant.parse("2026-04-02T00:00:00Z")));
        entity.setMetadata(new StageMetadata(stage, "v1", "test", Instant.parse("2026-04-02T00:00:00Z")));
    }
}
