# 当前代码实现说明书

## 1. 系统总览
项目是一个基于 Spring Boot 的多智能体编排系统，主流程是：
1. 接收任务（API）
2. 按角色执行智能体流水线（Product -> Planning -> Architecture -> Coding -> QA -> Gatekeeper -> Release）
3. 通过状态机推进阶段并处理审批/失败
4. 输出发布建议、审计记录与测试摘要

---

## 2. 启动与配置

### AgentPocApplication
- 文件: src/main/java/com/example/agentpoc/AgentPocApplication.java
- 方法:
  - main(String[] args): Spring Boot 启动入口。

### 配置类
- src/main/java/com/example/agentpoc/config/LlmProperties.java
- src/main/java/com/example/agentpoc/config/WorkflowProperties.java
- src/main/java/com/example/agentpoc/config/GatekeeperProperties.java
- src/main/java/com/example/agentpoc/config/ChannelProperties.java
- 方法说明:
  - 以上为标准配置承载类，主要是构造器、getter/setter。
  - 用于绑定 application.yml 中 llm/workflow/gatekeeper/channel 配置项。

---

## 3. API 层

### AgentController
- 文件: src/main/java/com/example/agentpoc/api/AgentController.java
- 方法:
  - run(byte[] rawBody): 解析请求体并触发编排。
  - handleBadRequest(IllegalArgumentException ex): 返回 400 错误结构。
  - parseRequest(byte[] rawBody): 兼容 UTF-8/GB18030 的 JSON 解析。
  - toRequest(JsonNode node): 将 JSON 映射为 RunTaskRequest。

### GateAuditController
- 文件: src/main/java/com/example/agentpoc/api/GateAuditController.java
- 方法:
  - getByRequestId(String requestId): 查询网关审计结果。

### InternalChannelController
- 文件: src/main/java/com/example/agentpoc/api/InternalChannelController.java
- 方法:
  - execute(AgentChannelRequest request): 内部通道执行入口（HTTP adapter 回调）。

### DTO
- src/main/java/com/example/agentpoc/api/RunTaskRequest.java
- src/main/java/com/example/agentpoc/api/RunTaskResponse.java
- 方法说明:
  - 标准 getter/setter/构造器。
  - 分别承载 run 入参与出参（requestId、traceId、result）。

---

## 4. 编排与智能体管道

### AgentOrchestratorService
- 文件: src/main/java/com/example/agentpoc/service/AgentOrchestratorService.java
- 方法:
  - run(String task): 主编排入口，创建 requestId/traceId，推进状态机，执行管道，处理 Gatekeeper 阻断与发布。
  - approveDeployment(String requestId): 处理人工审批通过后的继续执行。

### AgentPipelineService
- 文件: src/main/java/com/example/agentpoc/agent/AgentPipelineService.java
- 方法:
  - runUntilGate(String requestId, String traceId, String task): 依次执行 PRODUCT/PLANNING/ARCHITECTURE/CODING/QA，生成测试摘要，再执行 GATEKEEPER。
  - runRelease(AgentExecutionContext context): 执行 RELEASE 并保存输出。

### AgentExecutor（接口）
- 文件: src/main/java/com/example/agentpoc/agent/AgentExecutor.java
- 方法:
  - role(): 返回执行器角色。
  - execute(AgentExecutionContext context): 执行角色逻辑。

### AgentExecutionContext
- 文件: src/main/java/com/example/agentpoc/agent/AgentExecutionContext.java
- 方法:
  - 标准 getter/setter。
  - putOutput/getOutput: 记录各角色输出。
  - putAttribute/getAttribute: 记录中间属性（如 testExecutionSummary、gateDecision）。

### AgentRole（枚举）
- 文件: src/main/java/com/example/agentpoc/agent/AgentRole.java
- 作用:
  - 定义 PRODUCT/PLANNING/ARCHITECTURE/CODING/QA/GATEKEEPER/RELEASE 角色。

### 执行器实现（executors 包）
- src/main/java/com/example/agentpoc/agent/executors/ProductAgentExecutor.java
- src/main/java/com/example/agentpoc/agent/executors/PlanningAgentExecutor.java
- src/main/java/com/example/agentpoc/agent/executors/ArchitectureAgentExecutor.java
- src/main/java/com/example/agentpoc/agent/executors/CodingAgentExecutor.java
- src/main/java/com/example/agentpoc/agent/executors/QaAgentExecutor.java
- src/main/java/com/example/agentpoc/agent/executors/GatekeeperAgentExecutor.java
- src/main/java/com/example/agentpoc/agent/executors/ReleaseAgentExecutor.java
- 方法说明（每个类一致）:
  - role(): 声明自己对应角色。
  - execute(AgentExecutionContext context): 根据前置角色输出构造提示词并调用 LlmClient 或规则引擎；GatekeeperAgentExecutor 会记录审计并写回 gateDecision。

---

## 5. 通道层（可插拔 InMemory/HTTP）

### AgentChannel（接口）
- 文件: src/main/java/com/example/agentpoc/channel/AgentChannel.java
- 方法:
  - execute(AgentRole role, AgentExecutionContext context): 通道执行统一入口。

### RoutingAgentChannel
- 文件: src/main/java/com/example/agentpoc/channel/RoutingAgentChannel.java
- 方法:
  - execute(AgentRole role, AgentExecutionContext context): 根据 channel.type 路由到 HTTP 或 InMemory 适配器。

### InMemoryChannelAdapter
- 文件: src/main/java/com/example/agentpoc/channel/InMemoryChannelAdapter.java
- 方法:
  - execute(AgentRole role, AgentExecutionContext context): 进程内直接调用 AgentChannelExecutionService。

### HttpChannelAdapter
- 文件: src/main/java/com/example/agentpoc/channel/HttpChannelAdapter.java
- 方法:
  - execute(AgentRole role, AgentExecutionContext context): 通过 /internal/channel/execute 发起 HTTP 调用并返回结果。

### AgentChannelExecutionService
- 文件: src/main/java/com/example/agentpoc/channel/AgentChannelExecutionService.java
- 方法:
  - execute(AgentRole role, AgentExecutionContext context): 找到对应 AgentExecutor 并执行。

### 通道请求/响应 DTO
- src/main/java/com/example/agentpoc/channel/AgentChannelRequest.java
- src/main/java/com/example/agentpoc/channel/AgentChannelResponse.java
- 方法说明:
  - 标准 getter/setter，用于内部 HTTP 通道传输。

---

## 6. LLM 接入层

### LlmClient（接口）
- 文件: src/main/java/com/example/agentpoc/llm/LlmClient.java
- 方法:
  - generate(String systemPrompt, String userPrompt, String traceId): 统一大模型调用接口。

### OpenAiCompatibleLlmClient
- 文件: src/main/java/com/example/agentpoc/llm/OpenAiCompatibleLlmClient.java
- 方法:
  - generate(...): 调 OpenAI 兼容接口；失败时 fallback。
  - buildBody(...): 组装 chat completions 请求体。
  - extractContent(String responseBody): 提取 choices[0].message.content。
  - decodeResponseBody(byte[] bodyBytes): 响应字节解码（UTF-8 优先，GB18030 回退）。

---

## 7. Gatekeeper 规则与审计

### GateRuleEngineService
- 文件: src/main/java/com/example/agentpoc/gatekeeper/GateRuleEngineService.java
- 方法:
  - evaluate(GateEvaluationInput input): 执行所有 gate 规则并输出 GO/NO_GO。
  - containsAnyKeyword(...): 关键词命中检查。
  - violatesMinCoverage(...): 覆盖率规则检查。

### GateAuditService
- 文件: src/main/java/com/example/agentpoc/gatekeeper/GateAuditService.java
- 方法:
  - record(...): 写入审计记录。
  - findByRequestId(String requestId): 按 request 查询审计。

### Gate 决策相关模型
- src/main/java/com/example/agentpoc/gatekeeper/GateDecision.java
- src/main/java/com/example/agentpoc/gatekeeper/GateEvaluationInput.java
- src/main/java/com/example/agentpoc/gatekeeper/GateAuditRecord.java
- src/main/java/com/example/agentpoc/gatekeeper/GateRuleConfig.java
- src/main/java/com/example/agentpoc/gatekeeper/GateDecisionStatus.java (enum)
- src/main/java/com/example/agentpoc/gatekeeper/GateRuleType.java (enum)
- 方法说明:
  - 主要为标准 getter/setter。
  - GateDecision 提供 toCompactResult()，用于简要输出决策文本。

---

## 8. 工作流状态机

### WorkflowStateMachineService
- 文件: src/main/java/com/example/agentpoc/workflow/WorkflowStateMachineService.java
- 方法:
  - start(String requestId, String traceId): 创建并注册流程。
  - get(String requestId): 查询流程实例。
  - moveToNext(String requestId): 推进到下阶段。
  - markFailed(String requestId, String reason): 标记失败。
  - requestApproval(String requestId, Duration timeout): 进入审批阻塞状态。
  - approve(String requestId): 审批通过并恢复 RUNNING。
  - markTimedOutApprovals(): 批量标记审批超时。
  - requireRunning(String requestId): 内部校验流程状态。

### WorkflowExecution
- 文件: src/main/java/com/example/agentpoc/workflow/WorkflowExecution.java
- 方法:
  - 标准 getter/setter/构造器，承载流程运行态数据。

### WorkflowRunStatus（枚举）
- 文件: src/main/java/com/example/agentpoc/workflow/WorkflowRunStatus.java
- 作用:
  - 定义 RUNNING/BLOCKED_APPROVAL/DONE/FAILED 等状态。

---

## 9. Testing 工厂化

### TestPlanService
- 文件: src/main/java/com/example/agentpoc/testing/TestPlanService.java
- 方法:
  - createPlanJson(String requestId, String traceId, String codingOutput): 生成结构化测试计划 JSON。
  - parseAndValidate(String planJson): 用 schema 校验并解析测试计划。
  - createCase(...): 内部生成测试用例对象。

### TestingOrchestratorService
- 文件: src/main/java/com/example/agentpoc/testing/TestingOrchestratorService.java
- 方法:
  - execute(...): 执行契约测试与回归选择，汇总 TestExecutionSummary。

### ContractTestService
- 文件: src/main/java/com/example/agentpoc/testing/ContractTestService.java
- 方法:
  - run(TestPlan plan): 运行契约测试并返回是否通过。

### RegressionSelectionService
- 文件: src/main/java/com/example/agentpoc/testing/RegressionSelectionService.java
- 方法:
  - select(TestPlan plan, String codingOutput): 选择回归测试集。

### testing.model 下对象
- src/main/java/com/example/agentpoc/testing/model/TestPlan.java
- src/main/java/com/example/agentpoc/testing/model/TestCaseSpec.java
- src/main/java/com/example/agentpoc/testing/model/TestExecutionSummary.java
- src/main/java/com/example/agentpoc/testing/model/TestType.java
- 方法说明:
  - TestType 为枚举。
  - 其余为标准 getter/setter/构造器，承载测试计划与执行摘要。

---

## 10. 领域对象（domain）

### 10.1 base 包
- src/main/java/com/example/agentpoc/domain/base/TraceContext.java
- src/main/java/com/example/agentpoc/domain/base/StageMetadata.java
- src/main/java/com/example/agentpoc/domain/base/IdentifiedEntity.java
- src/main/java/com/example/agentpoc/domain/base/VersionedSpec.java
- src/main/java/com/example/agentpoc/domain/base/Traceable.java
- 方法说明:
  - Traceable: traceContext()/setTraceContext()。
  - 其余主要为构造器与 getter/setter。

### 10.2 enums 包
- src/main/java/com/example/agentpoc/domain/enums/WorkflowStage.java
- src/main/java/com/example/agentpoc/domain/enums/RiskLevel.java
- src/main/java/com/example/agentpoc/domain/enums/TestStatus.java
- src/main/java/com/example/agentpoc/domain/enums/DeploymentEnvironment.java
- src/main/java/com/example/agentpoc/domain/enums/DeploymentStrategy.java
- 方法说明:
  - 枚举常量定义，无业务方法。

### 10.3 spec 主对象
- src/main/java/com/example/agentpoc/domain/spec/RequirementSpec.java
- src/main/java/com/example/agentpoc/domain/spec/TaskPlan.java
- src/main/java/com/example/agentpoc/domain/spec/ArchitectureSpec.java
- src/main/java/com/example/agentpoc/domain/spec/CodeChangeSet.java
- src/main/java/com/example/agentpoc/domain/spec/TestReport.java
- src/main/java/com/example/agentpoc/domain/spec/DeploymentRecord.java
- 方法说明（每个类通用）:
  - 标准 getter/setter。
  - validate(): 返回 ValidationResult，做核心字段校验。

### 10.4 spec.sub 子对象
- src/main/java/com/example/agentpoc/domain/spec/sub/NfrSpec.java
- src/main/java/com/example/agentpoc/domain/spec/sub/TaskItem.java
- src/main/java/com/example/agentpoc/domain/spec/sub/AdrDecision.java
- src/main/java/com/example/agentpoc/domain/spec/sub/InterfaceContract.java
- src/main/java/com/example/agentpoc/domain/spec/sub/UnitTestSummary.java
- src/main/java/com/example/agentpoc/domain/spec/sub/IntegrationTestSummary.java
- src/main/java/com/example/agentpoc/domain/spec/sub/DeploymentHealth.java
- 方法说明:
  - 标准 getter/setter/构造器，作为聚合对象字段。

### 10.5 validation 包
- src/main/java/com/example/agentpoc/domain/validation/DomainValidatable.java
  - validate(): 领域对象校验约定。
- src/main/java/com/example/agentpoc/domain/validation/ValidationResult.java
  - ok()/fail(...): 构造校验结果。
- src/main/java/com/example/agentpoc/domain/validation/SchemaDocumentType.java (enum)
- src/main/java/com/example/agentpoc/domain/validation/SchemaValidationResult.java
  - 标准 getter/setter/构造器，承载 schema 校验结果。
- src/main/java/com/example/agentpoc/domain/validation/SchemaValidationService.java
  - init(): 加载 schema。
  - validate(SchemaDocumentType type, JsonNode payload): 执行 schema 校验。

---

## 11. 旧版事件总线兼容层（comm + service）

### comm 包
- src/main/java/com/example/agentpoc/comm/InMemoryEventBus.java
  - subscribe(Class<T> eventType, Consumer<T> handler): 订阅事件。
  - publish(Object event): 发布事件。
- src/main/java/com/example/agentpoc/comm/TaskSubmittedEvent.java
- src/main/java/com/example/agentpoc/comm/TaskDecomposedEvent.java
- src/main/java/com/example/agentpoc/comm/TaskCompletedEvent.java
- 方法说明:
  - 事件类为标准构造器 + getter。

### 旧服务类
- src/main/java/com/example/agentpoc/service/AgentAService.java
- src/main/java/com/example/agentpoc/service/AgentBService.java
- 方法说明:
  - 主要用于早期双智能体 PoC（事件总线链路），现主流程以 AgentPipelineService + AgentOrchestratorService 为主。

---

## 12. 建议阅读顺序
1. AgentController -> AgentOrchestratorService -> AgentPipelineService
2. 执行器（executors）+ OpenAiCompatibleLlmClient
3. GateRuleEngineService + GateAuditService
4. WorkflowStateMachineService
5. testing 包（TestPlanService / TestingOrchestratorService）
6. domain/spec 与 validation

这样可以先建立“主链路认知”，再补齐“领域模型细节”。
