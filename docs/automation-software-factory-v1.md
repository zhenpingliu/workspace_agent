# 自动化软件工厂 v1 详细蓝图（Java）

## 1. 目标与边界

### 1.1 目标

构建一个可持续运行的 AI 驱动研发流水线，覆盖：
- 提出需求
- 需求拆解
- 架构设计
- 编码实现
- 测试验证
- 部署发布

并且具备以下能力：
- 可追踪：每个需求都能追溯到设计、代码、测试、部署。
- 可治理：质量闸门、审批策略、审计日志可配置。
- 可扩展：从当前单进程 PoC 平滑升级到多服务与异步编排。

### 1.2 非目标（v1 暂不做）

- 全自动生产发布（高风险变更仍需人工审批）。
- 全代码库无约束自动改写（仅允许在策略范围内改动）。
- 跨组织多租户计费与复杂配额系统。

---

## 2. 总体架构（四层）

### 2.1 控制平面（Control Plane）

职责：编排流程、管理状态、处理重试与补偿、触发人工审批。

推荐：
- v1: Spring Boot + 有限状态机（自定义）
- v2: Spring Boot + Temporal（长流程、可恢复、可回放）

### 2.2 执行平面（Execution Plane）

职责：按角色执行任务。

Agent 列表：
- Product Agent
- Planning Agent
- Architecture Agent
- Coding Agent
- QA Agent
- Release Agent
- Gatekeeper Agent

### 2.3 知识平面（Knowledge Plane）

职责：给 Agent 提供上下文与规范。

资产：
- 业务需求模板
- 架构规范与 ADR
- 代码规范与最佳实践
- 测试策略与历史缺陷
- 部署策略与回滚手册

### 2.4 治理平面（Governance Plane）

职责：保障安全、质量、合规、成本。

能力：
- RBAC 权限
- 审批流
- 策略引擎（质量闸门）
- 观测与审计
- Token/调用成本控制

### 2.5 交付与部署层（GitLab + Docker，非 K8s）

职责：完成构建、镜像发布、环境部署、回滚与发布审计。

推荐：
- CI：GitLab CI（.gitlab-ci.yml）
- 制品：Docker Image（GitLab Container Registry）
- 部署目标：VM/物理机（systemd + docker run）或 Docker Compose
- 回滚：基于镜像 tag 的一键回滚（上一个稳定版本）

---

## 3. Agent Prompt 职责边界

所有 Agent 采用统一契约：
- 输入：结构化 JSON + 必要上下文
- 输出：严格 JSON（禁止自由格式）
- 禁止：越权工具调用、未授权仓库改动、绕过闸门直接发布

### 3.1 Product Agent（需求结构化）

- 输入：业务目标、约束、验收条件。
- 输出：标准化需求对象（Scope、NFR、Acceptance Criteria）。
- 约束：不做技术选型，不做代码方案。

### 3.2 Planning Agent（任务拆解）

- 输入：需求对象。
- 输出：Epic/Story/Task、依赖图、优先级、工作量区间。
- 约束：不生成代码，仅生成计划与依赖。

### 3.3 Architecture Agent（架构设计）

- 输入：需求对象 + 任务拆解结果。
- 输出：架构决策（ADR）、接口契约、数据模型、风险清单。
- 约束：必须输出替代方案对比与取舍理由。

### 3.4 Coding Agent（代码实现）

- 输入：架构契约 + 任务项 + 代码上下文。
- 输出：变更补丁、变更说明、影响面、回滚点。
- 约束：只改白名单路径；必须补充测试。
- 护栏：当检测到越界改动时，执行平面应支持自动回滚（按文件粒度）并回传审计字段（`disallowedFiles`、`rollback`）。

### 3.5 QA Agent（测试与质量验证）

- 输入：代码变更 + 测试基线。
- 输出：测试结果、覆盖率、缺陷列表、风险等级。
- 约束：不可跳过失败项；不可伪造通过结论。

### 3.6 Release Agent（部署与回滚）

- 输入：构建产物、环境策略、发布窗口。
- 输出：发布记录、健康检查结果、回滚结果。
- 约束：高风险变更必须等待人工批准；发布仅面向 Docker 运行环境（非 K8s）。

### 3.7 Gatekeeper Agent（闸门裁决）

- 输入：各阶段报告。
- 输出：GO / NO-GO + 理由 + 阻塞项。
- 约束：按策略规则判定，不允许绕过策略。

---

## 4. 阶段 I/O JSON Schema（v1 简版）

说明：以下为最小可行 Schema，可直接落库与消息化。

### 4.1 RequirementSpec

```json
{
  "$schema": "https://json-schema.org/draft/2020-12/schema",
  "title": "RequirementSpec",
  "type": "object",
  "required": ["requirementId", "title", "businessGoal", "scope", "acceptanceCriteria", "priority"],
  "properties": {
    "requirementId": {"type": "string"},
    "title": {"type": "string"},
    "businessGoal": {"type": "string"},
    "scope": {"type": "array", "items": {"type": "string"}},
    "outOfScope": {"type": "array", "items": {"type": "string"}},
    "nfr": {
      "type": "object",
      "properties": {
        "latencyMs": {"type": "integer"},
        "availability": {"type": "string"},
        "securityLevel": {"type": "string"}
      },
      "additionalProperties": false
    },
    "acceptanceCriteria": {"type": "array", "items": {"type": "string"}},
    "priority": {"type": "string", "enum": ["P0", "P1", "P2", "P3"]}
  },
  "additionalProperties": false
}
```

### 4.2 TaskPlan

```json
{
  "$schema": "https://json-schema.org/draft/2020-12/schema",
  "title": "TaskPlan",
  "type": "object",
  "required": ["planId", "requirementId", "tasks"],
  "properties": {
    "planId": {"type": "string"},
    "requirementId": {"type": "string"},
    "tasks": {
      "type": "array",
      "items": {
        "type": "object",
        "required": ["taskId", "title", "ownerAgent", "dependsOn", "definitionOfDone"],
        "properties": {
          "taskId": {"type": "string"},
          "title": {"type": "string"},
          "ownerAgent": {"type": "string"},
          "dependsOn": {"type": "array", "items": {"type": "string"}},
          "estimate": {"type": "string"},
          "risk": {"type": "string", "enum": ["LOW", "MEDIUM", "HIGH"]},
          "definitionOfDone": {"type": "array", "items": {"type": "string"}}
        },
        "additionalProperties": false
      }
    }
  },
  "additionalProperties": false
}
```

### 4.3 ArchitectureSpec

```json
{
  "$schema": "https://json-schema.org/draft/2020-12/schema",
  "title": "ArchitectureSpec",
  "type": "object",
  "required": ["architectureId", "requirementId", "adr", "interfaces", "dataModel"],
  "properties": {
    "architectureId": {"type": "string"},
    "requirementId": {"type": "string"},
    "adr": {
      "type": "array",
      "items": {
        "type": "object",
        "required": ["decision", "options", "rationale"],
        "properties": {
          "decision": {"type": "string"},
          "options": {"type": "array", "items": {"type": "string"}},
          "rationale": {"type": "string"}
        },
        "additionalProperties": false
      }
    },
    "interfaces": {
      "type": "array",
      "items": {
        "type": "object",
        "required": ["name", "protocol", "schemaRef"],
        "properties": {
          "name": {"type": "string"},
          "protocol": {"type": "string", "enum": ["REST", "gRPC", "MQ", "EventBus"]},
          "schemaRef": {"type": "string"}
        },
        "additionalProperties": false
      }
    },
    "dataModel": {"type": "array", "items": {"type": "string"},
      "minItems": 1
    }
  },
  "additionalProperties": false
}
```

### 4.4 CodeChangeSet

```json
{
  "$schema": "https://json-schema.org/draft/2020-12/schema",
  "title": "CodeChangeSet",
  "type": "object",
  "required": ["changeId", "taskId", "files", "testsAdded", "rollbackPlan"],
  "properties": {
    "changeId": {"type": "string"},
    "taskId": {"type": "string"},
    "files": {"type": "array", "items": {"type": "string"}},
    "testsAdded": {"type": "array", "items": {"type": "string"}},
    "riskLevel": {"type": "string", "enum": ["LOW", "MEDIUM", "HIGH"]},
    "rollbackPlan": {"type": "string"}
  },
  "additionalProperties": false
}
```

### 4.5 TestReport

```json
{
  "$schema": "https://json-schema.org/draft/2020-12/schema",
  "title": "TestReport",
  "type": "object",
  "required": ["reportId", "changeId", "unit", "integration", "status"],
  "properties": {
    "reportId": {"type": "string"},
    "changeId": {"type": "string"},
    "unit": {
      "type": "object",
      "required": ["passed", "failed", "coverage"],
      "properties": {
        "passed": {"type": "integer"},
        "failed": {"type": "integer"},
        "coverage": {"type": "number"}
      },
      "additionalProperties": false
    },
    "integration": {
      "type": "object",
      "required": ["passed", "failed"],
      "properties": {
        "passed": {"type": "integer"},
        "failed": {"type": "integer"}
      },
      "additionalProperties": false
    },
    "securityFindings": {"type": "array", "items": {"type": "string"}},
    "status": {"type": "string", "enum": ["PASS", "FAIL", "BLOCKED"]}
  },
  "additionalProperties": false
}
```

### 4.6 DeploymentRecord

```json
{
  "$schema": "https://json-schema.org/draft/2020-12/schema",
  "title": "DeploymentRecord",
  "type": "object",
  "required": ["deployId", "changeId", "environment", "strategy", "status"],
  "properties": {
    "deployId": {"type": "string"},
    "changeId": {"type": "string"},
    "environment": {"type": "string", "enum": ["DEV", "SIT", "UAT", "PROD"]},
    "strategy": {"type": "string", "enum": ["ROLLING", "BLUE_GREEN", "CANARY"]},
    "approvalRequired": {"type": "boolean"},
    "healthCheck": {"type": "string"},
    "rollbackExecuted": {"type": "boolean"},
    "status": {"type": "string", "enum": ["SUCCESS", "FAILED", "ROLLED_BACK"]}
  },
  "additionalProperties": false
}
```

---

## 5. 质量闸门（Gate Policy）

进入下一阶段前必须满足：
- 构建成功
- 单测通过率 = 100%
- 关键路径集成测试通过
- 代码覆盖率 >= 70%（v1）
- 无高危漏洞（HIGH/CRITICAL）
- 变更说明、回滚方案、影响面分析齐全

生产发布额外要求：
- 人工审批通过（至少 1 名 Tech Lead）
- 灰度健康检查通过
- 回滚演练通过（最近一次在有效期内）

---

## 6. 从当前 PoC 演进的按周计划

你当前已具备：
- 双 Agent 最小闭环
- 同进程事件总线通信
- REST 入口

### Week 1：流程对象标准化

目标：把“文本流”变成“结构化流”。

任务：
- 引入 RequirementSpec/TaskPlan/ArchitectureSpec 等对象模型。
- 所有 Agent 输出改为严格 JSON。
- 增加 schema 校验（失败即回退重试）。

验收：
- 每次执行都能产生可落库的结构化对象。

### Week 2：加入 Gatekeeper 与策略引擎

目标：让流程具备“放行/阻断”能力。

任务：
- 新增 Gatekeeper Agent。
- 引入质量阈值配置（覆盖率、安全扫描、测试状态）。
- 增加 NO-GO 原因与阻塞项输出。

验收：
- 不满足策略时，流程自动阻断并给出可执行修复建议。

### Week 3：通信分层（EventBus + REST 可切换）

目标：支持跨进程通信，验证服务化可行性。

任务：
- 抽象 AgentChannel 接口。
- 提供 InMemoryEventBusChannel 与 HttpAgentChannel 两种实现。
- 通过配置切换通信模式。

验收：
- 同一流程在两种通信方式下均可完成。

### Week 4：测试工厂化

目标：从“有测试”升级到“测试资产可复用”。

任务：
- QA Agent 自动生成测试计划与用例清单。
- 引入契约测试（接口 schema 契约）。
- 增加回归测试触发与报告汇总。

验收：
- 每次变更自动产出 TestReport，并可追溯到 changeId。

### Week 5：部署自动化与审批流

目标：把发布纳入标准流程。

任务：
- Release Agent 接入 GitLab CI（含 build/test/image/deploy stages）。
- 接入 GitLab Container Registry，统一镜像命名与版本策略（branch-tag/semver）。
- 部署到非 K8s 环境（Docker Compose 或 systemd + docker run）。
- 加入环境策略（DEV/SIT/UAT/PROD）。
- 加入人工审批点与自动回滚。

验收：
- 在 DEV/SIT 可自动发布；在 PROD 必须审批。

### Week 6：观测与成本治理

目标：可运营、可优化。

任务：
- 接入 OpenTelemetry，打通 traceId 全链路。
- 统计 Token/调用成本/失败率/平均恢复时间。
- 增加仪表盘（成功率、时延、阻断原因分布）。

验收：
- 能按 requirementId 追踪全流程并量化效率收益。

---

## 7. 风险与控制

主要风险：
- 幻觉导致错误设计决策。
- Agent 越权改动或误删关键文件。
- 测试不足造成“自动化放大错误”。

控制措施：
- 强制结构化输出 + schema 校验。
- 文件改动白名单 + 必须 PR 审查。
- Gatekeeper 硬闸门 + 人工审批关键节点。
- 分环境发布 + 自动回滚。

---

## 8. 非 K8s 部署拓扑（GitLab + Docker）

推荐两种形态：
- 形态 A：单机/少量节点 Docker Compose（适合 v1/v1.5）
- 形态 B：多 VM 主机组 + systemd 管理容器（适合稳定扩展）

标准发布流程：
1. 开发分支触发 GitLab CI：编译、测试、静态扫描、镜像构建。
2. 镜像推送 GitLab Container Registry。
3. 手动或策略触发部署 Job：拉取目标 tag 并重启服务。
4. 执行健康检查与冒烟测试；失败则自动回滚到上一个稳定 tag。
5. 记录发布审计（发布人、commit、镜像 tag、回滚结果）。

环境建议：
- DEV：自动部署（每次合并）
- SIT/UAT：半自动（人工确认后部署）
- PROD：强制审批 + 窗口发布 + 回滚预案必填

---

## 9. v1 成功标准（可量化）

- 需求到 DEV 部署平均时长下降 >= 30%。
- 变更一次通过率 >= 70%。
- 流程中断后自动恢复成功率 >= 90%。
- 每个 requirementId 均具备完整追踪链路。

---

## 10. 你当前项目的下一步落地清单（立即可做）

1. 在现有工程中新增 `domain/spec` 包，落地 6 类 schema 对应 Java DTO。
2. 在 Orchestrator 中增加阶段状态机（`REQUIREMENT -> PLAN -> ARCH -> CODE -> TEST -> DEPLOY`）。
3. 增加 GatekeeperService 与规则配置文件（阈值可配置）。
4. 抽象通信接口 `AgentChannel`，将当前 EventBus 实现下沉为其中一个实现。
5. 给每阶段结果写入持久化存储（先本地文件或 H2，后续再换 DB）。
6. 打通 traceId 到日志与阶段对象，形成完整审计链。
7. 新增 `.gitlab-ci.yml`，定义 build/test/image/deploy 流水线。
8. 新增 `deploy/docker-compose` 或 `deploy/systemd` 目录，沉淀非 K8s 发布模板。
