# Java 双智能体通信 PoC

这是一个最小可运行示例：
- Agent A 负责任务拆解
- Agent B 负责执行与汇总
- 二者通过同进程事件总线通信

## 技术栈

- Java 17
- Spring Boot 3
- Maven
- OpenAI 兼容接口（无密钥时自动使用 mock 响应）

## 快速启动

1. 编译与测试

```bash
mvn test
```

2. 启动服务

```bash
mvn spring-boot:run
```

3. 调用接口

```bash
curl -X POST http://localhost:8080/api/agent/run \\
  -H "Content-Type: application/json" \\
  -d "{\"task\":\"帮我制定Java智能体学习路径\"}"
```

## OpenAI 兼容配置

在环境变量中设置：

- `OPENAI_API_KEY`

默认请求地址与模型位于 `src/main/resources/application.yml`。

## 关键流程

1. `POST /api/agent/run` 接收任务。
2. Orchestrator 发布 `TaskSubmittedEvent`。
3. Agent A 订阅并拆解任务，发布 `TaskDecomposedEvent`。
4. Agent B 订阅并执行任务，发布 `TaskCompletedEvent`。
5. Orchestrator 收到完成事件并返回结果。

## 前端控制台（异步工作流）

服务启动后可直接在浏览器访问：

- `http://localhost:8080/`

前端控制台已集成以下能力：

- 异步提交任务
- 状态轮询与分组看板
- 结果/审计/时间线查看
- 失败任务一键重试
- 本地记录导出 JSON
- 导入 JSON（预检确认，展示新增/覆盖统计）

### 异步接口

- `POST /api/agent/run-async`
- `GET /api/agent/status/{requestId}`
- `GET /api/agent/result/{requestId}`
- `GET /api/agent/audit/{requestId}`

## GitLab + Docker 交付（非 K8s）

仓库已提供以下交付模板：

- `.gitlab-ci.yml`：`test -> build_image -> deploy_dev -> deploy_sit -> deploy_prod`
- `Dockerfile`：构建运行镜像
- `deploy/docker-compose.yml`：非 K8s 部署编排
- `deploy/scripts/deploy.sh`：部署与健康检查
- `deploy/scripts/rollback.sh`：镜像回滚

需要在 GitLab CI 变量中配置：

- `DEPLOY_HOST`
- `DEPLOY_USER`
- `DEPLOY_SSH_KEY`
- `CI_REGISTRY_USER`
- `CI_REGISTRY_PASSWORD`

目标机部署目录建议：`/opt/agent-poc`，并提前安装 Docker 与 Docker Compose。

## CODING Agent 实际改码（Bridge + Worker）

当前工程已支持 `coding-agent.mode=VSCODE_COMMAND`，可通过脚本桥接到本地自动改码 worker。

默认工作区根目录统一为：`D:\autocodeworkspace`。

- bridge 在未设置 `CODING_BRIDGE_WORKSPACE_PATH` 时会默认使用该目录。
- worker 在未传入 workspace 时也会回退到该目录（可用 `VSCODE_DEFAULT_WORKSPACE` 覆盖）。

### 1. 启动本地 worker

在项目根目录执行：

```powershell
$env:VSCODE_AUTOCODE_COMMAND = "Write-Output 'TODO: replace with your VS Code/Copilot automation command'; exit 0"
powershell -NoProfile -ExecutionPolicy Bypass -File scripts/vscode-coding-worker.ps1 -CommandTimeoutSeconds 300
```

说明：

- `VSCODE_AUTOCODE_COMMAND` 是真正执行改码的命令。
- `VSCODE_AUTOCODE_MODE` 可选 `APPLY` 或 `PLAN`（默认 `APPLY`）。
- `VSCODE_ALLOWED_PATH_PREFIXES` 可选，使用 `;` 分隔（如 `src/main/java;src/test/java`），用于限制允许被修改的路径前缀。
- `VSCODE_AUTO_ROLLBACK_DISALLOWED` 可选（`true/false`），开启后当检测到越界改动会尝试 `git restore` 按文件回滚。
- worker 会对改码命令执行超时控制（默认 300 秒，可通过 `-CommandTimeoutSeconds` 调整）。
- worker 会接收 bridge 传来的任务上下文，并将其注入为环境变量：
  - `AGENT_REQUEST_ID`
  - `AGENT_TRACE_ID`
  - `AGENT_ORIGINAL_TASK`
  - `AGENT_ARCH_OUTPUT`
  - `AGENT_WORKSPACE`

### 2. 启动应用（使用 local-vscode）

```powershell
$env:SPRING_PROFILES_ACTIVE = "local-vscode"
mvn spring-boot:run
```

### 3. 触发 CODING 阶段

```powershell
$body = @{
  role = "CODING"
  context = @{
    requestId = "manual-coding-001"
    traceId = "trace-coding-001"
    originalTask = "新增健康检查接口并补充测试"
    outputs = @{ ARCHITECTURE = "请新增/healthz并补充对应测试" }
  }
} | ConvertTo-Json -Depth 8

Invoke-RestMethod -Method Post \
  -Uri "http://127.0.0.1:8080/internal/channel/execute" \
  -ContentType "application/json; charset=utf-8" \
  -Body $body
```

### 4. 链路行为

- `scripts/vscode-coding-bridge.ps1` 会调用 `http://127.0.0.1:7777/execute`（可用 `CODING_BRIDGE_WORKER_URL` 覆盖）。
- bridge 可通过 `CODING_BRIDGE_MODE` 传递执行模式（`APPLY`/`PLAN`）。
- worker 执行 `VSCODE_AUTOCODE_COMMAND`。
- 执行结果、变更文件、命令退出码会返回给 CODING Agent。
- 如果配置了 `VSCODE_ALLOWED_PATH_PREFIXES`，worker 会在返回中标注 `disallowedFiles` 并将 `success=false`。
- 如果同时开启 `VSCODE_AUTO_ROLLBACK_DISALLOWED=true`，worker 会尝试自动回滚越界文件，并在响应中返回 `rollback` 结果。
- 每次 worker 执行都会生成运行日志：`build/agent-bridge/worker-run-*.json`。
- 随后 `CodingAgentExecutor` 按配置执行 `verify-command`（默认 `mvn -q -DskipTests compile`）。
