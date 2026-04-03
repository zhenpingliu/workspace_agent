const STORAGE_KEY = "agent-console-tasks-v2";
const POLL_FAST_MS = 2000;
const POLL_SLOW_MS = 5000;
const HYDRATE_INTERVAL_MS = 15000;
const TERMINAL_STATES = new Set(["COMPLETED", "FAILED"]);
const STATUS_ORDER = ["RUNNING", "WAITING_APPROVAL", "PENDING", "COMPLETED", "FAILED", "UNKNOWN"];
const PIPELINE_NODES = ["PENDING", "RUNNING", "WAITING_APPROVAL", "COMPLETED", "FAILED"];
const AGENT_PIPELINE_FALLBACK = [
  { key: "REQUIREMENT", name: "需求提交", status: "COMPLETED" },
  { key: "PRODUCT", name: "需求澄清 Agent", status: "PENDING" },
  { key: "PLANNING", name: "任务拆解 Agent", status: "PENDING" },
  { key: "ARCHITECTURE", name: "架构设计 Agent", status: "PENDING" },
  { key: "CODING", name: "编码实现 Agent", status: "PENDING" },
  { key: "QA", name: "测试验证 Agent", status: "PENDING" },
  { key: "GATEKEEPER", name: "质量门禁 Agent", status: "PENDING" },
  { key: "RELEASE", name: "发布执行 Agent", status: "PENDING" }
];

const form = document.getElementById("task-form");
const taskInput = document.getElementById("task-input");
const polishBtn = document.getElementById("polish-btn");
const requestKeyInput = document.getElementById("request-key-input");
const submitBtn = document.getElementById("submit-btn");
const taskList = document.getElementById("task-list");
const taskCount = document.getElementById("task-count");
const flash = document.getElementById("flash");
const exportBtn = document.getElementById("export-btn");
const reloadBtn = document.getElementById("reload-btn");
const importInput = document.getElementById("import-input");
const clearBtn = document.getElementById("clear-btn");
const searchInput = document.getElementById("search-input");
const statusFilter = document.getElementById("status-filter");
const drawer = document.getElementById("result-drawer");
const drawerClose = document.getElementById("drawer-close");
const copyResultBtn = document.getElementById("copy-result-btn");
const refreshStatusBtn = document.getElementById("refresh-status-btn");
const refreshResultBtn = document.getElementById("refresh-result-btn");
const drawerMeta = document.getElementById("drawer-meta");
const drawerResult = document.getElementById("drawer-result");
const drawerAudit = document.getElementById("drawer-audit");
const drawerTimeline = document.getElementById("drawer-timeline");
const importModal = document.getElementById("import-modal");
const importSummary = document.getElementById("import-summary");
const importPreview = document.getElementById("import-preview");
const importCancelBtn = document.getElementById("import-cancel-btn");
const importConfirmBtn = document.getElementById("import-confirm-btn");

let tasks = loadTasks();
let pollTimer = null;
let hydrateTimer = null;
let pollInFlight = false;
let activeDrawerTask = null;
let pendingImportTasks = null;

render();
startPolling();
hydrateTasksFromServer();
startHydrationLoop();

form.addEventListener("submit", async (event) => {
  event.preventDefault();

  const task = taskInput.value.trim();
  const requestKey = requestKeyInput.value.trim();

  if (!task) {
    showFlash("Task 不能为空。", true);
    return;
  }

  setSubmitting(true);
  try {
    const payload = { task };
    if (requestKey) {
      payload.requestKey = requestKey;
    }

    const response = await fetch("/api/agent/run-async", {
      method: "POST",
      headers: { "Content-Type": "application/json; charset=UTF-8" },
      body: JSON.stringify(payload)
    });

    const data = await response.json().catch(() => ({}));
    if (!response.ok) {
      throw new Error(data.error || "提交失败，请稍后重试");
    }

    upsertTask({
      requestId: data.requestId,
      task,
      requestKey: requestKey || null,
      status: "PENDING",
      currentStage: "QUEUED",
      createdAt: new Date().toISOString(),
      lastUpdatedAt: new Date().toISOString(),
      failureReason: null,
      traceId: null
    });

    taskInput.value = "";
    requestKeyInput.value = "";
    showFlash(`任务已提交，requestId: ${data.requestId}`);
  } catch (error) {
    showFlash(error.message || "提交失败", true);
  } finally {
    setSubmitting(false);
  }
});

if (polishBtn) {
polishBtn.addEventListener("click", async () => {
  const raw = taskInput.value.trim();
  if (!raw) {
    showFlash("请先输入任务再进行润色。", true);
    return;
  }

  setPolishLoading(true);
  try {
    const response = await fetch("/api/agent/polish", {
      method: "POST",
      headers: { "Content-Type": "application/json; charset=UTF-8" },
      body: JSON.stringify({ task: raw })
    });
    const data = await response.json().catch(() => ({}));
    if (!response.ok) {
      throw new Error(data.error || "润色失败，请稍后重试");
    }

    const polished = (data.task || "").trim();
    if (!polished) {
      throw new Error("润色结果为空");
    }
    taskInput.value = polished;
    showFlash("已完成任务润色，可以直接提交。", false);
  } catch (error) {
    showFlash(`润色失败: ${error.message}`, true);
  } finally {
    setPolishLoading(false);
  }
});
}

if (clearBtn) {
clearBtn.addEventListener("click", () => {
  tasks = [];
  persistTasks();
  render();
  closeDrawer();
  showFlash("已清空本地任务记录。");
});
}

if (exportBtn) {
  exportBtn.addEventListener("click", exportTasks);
}
if (reloadBtn) {
  reloadBtn.addEventListener("click", async () => {
    await hydrateTasksFromServer(false);
    showFlash("已刷新项目列表。", false);
  });
}
if (importInput) {
  importInput.addEventListener("change", importTasks);
}
if (importCancelBtn) {
  importCancelBtn.addEventListener("click", closeImportModal);
}
if (importConfirmBtn) {
  importConfirmBtn.addEventListener("click", confirmImportTasks);
}

if (drawerClose) {
  drawerClose.addEventListener("click", closeDrawer);
}
if (copyResultBtn) {
  copyResultBtn.addEventListener("click", copyDrawerResult);
}
if (searchInput) {
  searchInput.addEventListener("input", render);
}
if (statusFilter) {
  statusFilter.addEventListener("change", render);
}
if (refreshStatusBtn) {
refreshStatusBtn.addEventListener("click", async () => {
  if (!activeDrawerTask) {
    return;
  }
  await refreshOne(activeDrawerTask, true);
  renderDrawerTimeline(activeDrawerTask);
});
}
if (refreshResultBtn) {
refreshResultBtn.addEventListener("click", async () => {
  if (!activeDrawerTask) {
    return;
  }
  await fetchResult(activeDrawerTask);
});
}

function setSubmitting(loading) {
  submitBtn.disabled = loading;
  submitBtn.textContent = loading ? "提交中..." : "提交异步任务";
}

function setPolishLoading(loading) {
  if (!polishBtn) {
    return;
  }
  polishBtn.disabled = loading;
  polishBtn.textContent = loading ? "润色中..." : "一键润色";
}

function normalizeStatus(status) {
  const s = String(status || "").trim().toUpperCase();
  if (!s) {
    return "UNKNOWN";
  }
  switch (s) {
    case "DONE":
      return "COMPLETED";
    case "BLOCKED_APPROVAL":
      return "WAITING_APPROVAL";
    case "ACCEPTED":
      return "PENDING";
    case "RUNNING":
    case "WAITING_APPROVAL":
    case "PENDING":
    case "COMPLETED":
    case "FAILED":
      return s;
    default:
      return "UNKNOWN";
  }
}

function loadTasks() {
  try {
    const raw = localStorage.getItem(STORAGE_KEY);
    if (!raw) {
      return [];
    }
    const parsed = JSON.parse(raw);
    if (!Array.isArray(parsed)) {
      return [];
    }
    return parsed.map(normalizeTask);
  } catch {
    return [];
  }
}

function normalizeTask(task) {
  const normalized = { ...task };
  normalized.status = normalizeStatus(normalized.status || "PENDING");
  if (normalized.agentPipeline && Array.isArray(normalized.agentPipeline.nodes)) {
    normalized.agentPipeline = normalizeAgentPipeline(normalized.agentPipeline);
  }
  if (!Array.isArray(normalized.history)) {
    normalized.history = [];
  }
  if (normalized.history.length === 0) {
    normalized.history.push({
      at: normalized.createdAt || new Date().toISOString(),
      status: normalized.status,
      stage: normalized.currentStage || "QUEUED"
    });
  }
  return normalized;
}

function persistTasks() {
  localStorage.setItem(STORAGE_KEY, JSON.stringify(tasks));
}

function persistAndRefresh() {
  persistTasks();
  render();
  startPolling();
}

async function hydrateTasksFromServer(silent = false) {
  try {
    const response = await fetch("/api/agent/tasks");
    const data = await response.json().catch(() => ([]));
    if (!response.ok) {
      throw new Error((data && data.error) || "任务列表加载失败");
    }
    if (!Array.isArray(data) || data.length === 0) {
      return;
    }

    let changed = false;
    for (const item of data) {
      if (!item || !item.requestId) {
        continue;
      }
      const action = mergeTask({
        requestId: item.requestId,
        traceId: item.traceId || null,
        status: item.status || "UNKNOWN",
        currentStage: item.currentStage || "-",
        failureReason: item.failureReason || null,
        createdAt: item.createdAt || new Date().toISOString(),
        lastUpdatedAt: item.updatedAt || item.createdAt || new Date().toISOString()
      });
      changed = changed || action === "inserted" || action === "updated";
    }

    if (changed) {
      persistAndRefresh();
    }
  } catch (error) {
    if (!silent) {
      showFlash(`数据库任务加载失败: ${error.message}`, true);
    }
  }
}

function startHydrationLoop() {
  if (hydrateTimer) {
    clearInterval(hydrateTimer);
  }

  hydrateTimer = setInterval(() => {
    hydrateTasksFromServer(true);
  }, HYDRATE_INTERVAL_MS);
}

function upsertTask(next) {
  const now = new Date().toISOString();
  const normalizedNext = normalizeTask(next);
  const index = tasks.findIndex((item) => item.requestId === next.requestId);
  if (index >= 0) {
    const prev = tasks[index];
    const merged = { ...prev, ...normalizedNext };
    if (!normalizedNext.agentPipeline && prev.agentPipeline) {
      merged.agentPipeline = prev.agentPipeline;
    }
    merged.lastUpdatedAt = now;
    merged.history = Array.isArray(prev.history) ? [...prev.history] : [];
    if (prev.status !== merged.status || prev.currentStage !== merged.currentStage) {
      merged.history.push({ at: now, status: merged.status || "UNKNOWN", stage: merged.currentStage || "-" });
    }
    tasks[index] = merged;
  } else {
    tasks.unshift({
      ...normalizedNext,
      lastUpdatedAt: next.lastUpdatedAt || now,
      history: [{ at: next.createdAt || now, status: normalizedNext.status, stage: next.currentStage || "QUEUED" }]
    });
  }

  persistAndRefresh();
}

function mergeTask(next) {
  const now = new Date().toISOString();
  const normalizedNext = normalizeTask(next);
  const index = tasks.findIndex((item) => item.requestId === next.requestId);
  if (index >= 0) {
    const prev = tasks[index];
    const merged = { ...prev, ...normalizedNext };
    if (!normalizedNext.agentPipeline && prev.agentPipeline) {
      merged.agentPipeline = prev.agentPipeline;
    }
    merged.lastUpdatedAt = now;
    merged.history = Array.isArray(prev.history) ? [...prev.history] : [];
    if (prev.status !== merged.status || prev.currentStage !== merged.currentStage) {
      merged.history.push({ at: now, status: merged.status || "UNKNOWN", stage: merged.currentStage || "-" });
    }
    tasks[index] = merged;
    return "updated";
  }

  tasks.unshift({
    ...normalizedNext,
    lastUpdatedAt: next.lastUpdatedAt || now,
    history: [{ at: next.createdAt || now, status: normalizedNext.status, stage: next.currentStage || "QUEUED" }]
  });
  return "inserted";
}

function render() {
  const visibleTasks = getVisibleTasks();
  taskCount.textContent = `${visibleTasks.length}/${tasks.length} 个任务`;

  if (tasks.length === 0) {
    taskList.innerHTML = `<div class="task-card"><div class="task-stage">暂无项目记录，可先提交任务或点击“刷新列表”。</div></div>`;
    return;
  }

  if (visibleTasks.length === 0) {
    taskList.innerHTML = `<div class="task-card"><div class="task-stage">没有符合筛选条件的任务。</div></div>`;
    return;
  }

  taskList.innerHTML = renderGroupedTasks(visibleTasks);

  for (const button of taskList.querySelectorAll("button[data-action]")) {
    button.addEventListener("click", async () => {
      const requestId = button.dataset.id;
      const action = button.dataset.action;
      if (!requestId) {
        return;
      }
      if (action === "result") {
        await fetchResult(requestId);
      } else if (action === "audit") {
        await fetchAudit(requestId, true);
      } else if (action === "retry") {
        await retryTask(requestId);
      } else if (action === "pipeline-node") {
        await openAgentNodeDetails(requestId, button.dataset.nodeKey || "");
      } else {
        await refreshOne(requestId, true);
      }
    });
  }
}

function renderGroupedTasks(list) {
  const groups = new Map();
  for (const status of STATUS_ORDER) {
    groups.set(status, []);
  }
  for (const task of list) {
    const key = groups.has(task.status) ? task.status : "UNKNOWN";
    groups.get(key).push(task);
  }

  const sections = [];
  for (const status of STATUS_ORDER) {
    const items = groups.get(status);
    if (!items || items.length === 0) {
      continue;
    }
    sections.push(`
      <section class="task-group">
        <h3>${status} (${items.length})</h3>
        <div class="task-group-list">${items.map(renderTaskCard).join("")}</div>
      </section>
    `);
  }
  return sections.join("");
}

function renderTaskCard(task) {
  const badgeClass = statusClass(task.status);
  const failure = task.failureReason ? `<div class="task-error">failureReason: ${escapeHtml(task.failureReason)}</div>` : "";
  const title = task.task ? `${escapeHtml(task.task.slice(0, 44))}${task.task.length > 44 ? "..." : ""}` : "(无标题任务)";
  const retryBtn = task.status === "FAILED"
    ? `<button class="action-btn" data-action="retry" data-id="${task.requestId}">重试任务</button>`
    : "";
  const pipeline = renderAgentPipeline(task);

  return `
    <article class="task-card">
      <div class="task-top">
        <strong>${title}</strong>
        <span class="badge ${badgeClass}">${task.status || "UNKNOWN"}</span>
      </div>
      ${pipeline}
      <div class="task-id">requestId: ${escapeHtml(task.requestId || "-")}</div>
      <div class="task-stage">stage: ${escapeHtml(task.currentStage || "-")}</div>
      <div class="task-time">updatedAt: ${escapeHtml(task.lastUpdatedAt || task.createdAt || "-")}</div>
      ${failure}
      <div class="task-actions">
        <button class="action-btn" data-action="result" data-id="${task.requestId}">查看结果</button>
        <button class="action-btn" data-action="refresh" data-id="${task.requestId}">刷新状态</button>
        <button class="action-btn" data-action="audit" data-id="${task.requestId}">查看审计</button>
        ${retryBtn}
      </div>
    </article>
  `;
}

function renderPipeline(task) {
  const currentStatus = normalizeStatus(task.status);
  const visited = new Set((task.history || []).map((item) => normalizeStatus(item.status)).filter(Boolean));

  const html = PIPELINE_NODES.map((node, idx) => {
    const nodeState = getPipelineNodeState(node, currentStatus, visited);
    const lineState = idx < PIPELINE_NODES.length - 1
      ? getPipelineLineState(node, PIPELINE_NODES[idx + 1], currentStatus, visited)
      : "";

    const nodePart = `<div class="pipeline-step ${nodeState}"><span class="pipeline-dot"></span><span class="pipeline-label">${statusDisplayLabel(node)}</span></div>`;
    const linePart = idx < PIPELINE_NODES.length - 1 ? `<div class="pipeline-line ${lineState}"></div>` : "";
    return nodePart + linePart;
  }).join("");

  return `<div class="task-pipeline" role="img" aria-label="任务状态流水线">${html}</div>`;
}

function normalizeAgentPipeline(pipeline) {
  const nodes = Array.isArray(pipeline.nodes) ? pipeline.nodes : [];
  return {
    requestId: pipeline.requestId || "",
    traceId: pipeline.traceId || "",
    workflowStatus: pipeline.workflowStatus || "",
    currentStage: pipeline.currentStage || "",
    nodes: nodes.map((node) => ({
      key: String(node.key || "UNKNOWN"),
      name: String(node.name || node.key || "UNKNOWN"),
      status: normalizeStatus(node.status || "PENDING"),
      inputText: String(node.inputText || ""),
      outputText: String(node.outputText || "")
    }))
  };
}

function renderAgentPipeline(task) {
  const nodes = task.agentPipeline && Array.isArray(task.agentPipeline.nodes) && task.agentPipeline.nodes.length > 0
    ? task.agentPipeline.nodes
    : AGENT_PIPELINE_FALLBACK;

  const html = nodes.map((node, idx) => {
    const status = normalizeStatus(node.status);
    const nodeClass = agentNodeClass(status);
    const lineClass = idx < nodes.length - 1 ? agentLineClass(status, normalizeStatus(nodes[idx + 1].status)) : "";
    const label = escapeHtml(node.name || node.key || "UNKNOWN");
    const key = escapeHtml(node.key || "UNKNOWN");

    const nodePart = `
      <button class="pipeline-step agent-node ${nodeClass}" data-action="pipeline-node" data-id="${task.requestId}" data-node-key="${key}" title="点击查看节点详情">
        <span class="pipeline-dot"></span>
        <span class="pipeline-label">${label}</span>
      </button>
    `;
    const linePart = idx < nodes.length - 1 ? `<div class="pipeline-line ${lineClass}"></div>` : "";
    return nodePart + linePart;
  }).join("");

  return `<div class="task-pipeline" role="img" aria-label="Agent 节点流水线">${html}</div>`;
}

function agentNodeClass(status) {
  if (status === "COMPLETED") {
    return "done";
  }
  if (status === "RUNNING") {
    return "current";
  }
  if (status === "FAILED") {
    return "current failed";
  }
  if (status === "WAITING_APPROVAL") {
    return "current waiting";
  }
  return "pending";
}

function agentLineClass(leftStatus, rightStatus) {
  const leftDone = leftStatus === "COMPLETED";
  const rightDoneOrCurrent = rightStatus === "COMPLETED" || rightStatus === "RUNNING" || rightStatus === "WAITING_APPROVAL" || rightStatus === "FAILED";
  return leftDone && rightDoneOrCurrent ? "done" : "pending";
}

function statusDisplayLabel(status) {
  switch (status) {
    case "PENDING":
      return "PENDING";
    case "RUNNING":
      return "RUNNING";
    case "WAITING_APPROVAL":
      return "WAITING_APPROVAL";
    case "COMPLETED":
      return "COMPLETED";
    case "FAILED":
      return "FAILED";
    default:
      return status;
  }
}

function getPipelineNodeState(node, currentStatus, visited) {
  if (node === currentStatus) {
    return currentStatus === "FAILED" ? "current failed" : "current";
  }
  if (visited.has(node)) {
    return "done";
  }
  return "pending";
}

function getPipelineLineState(left, right, currentStatus, visited) {
  const leftState = getPipelineNodeState(left, currentStatus, visited);
  const rightState = getPipelineNodeState(right, currentStatus, visited);
  if ((leftState === "done" || leftState === "current") && (rightState === "done" || rightState === "current")) {
    return "done";
  }
  return "pending";
}

function getVisibleTasks() {
  const q = searchInput.value.trim().toLowerCase();
  const status = statusFilter.value;

  return tasks.filter((task) => {
    const statusOk = status === "ALL" || (task.status || "") === status;
    if (!statusOk) {
      return false;
    }
    if (!q) {
      return true;
    }
    const haystack = [task.task, task.requestId, task.currentStage, task.traceId]
      .filter(Boolean)
      .join(" ")
      .toLowerCase();
    return haystack.includes(q);
  });
}

function statusClass(status) {
  if (!status) {
    return "pending";
  }
  switch (status) {
    case "COMPLETED":
      return "completed";
    case "FAILED":
      return "failed";
    case "RUNNING":
      return "running";
    case "WAITING_APPROVAL":
      return "waiting_approval";
    default:
      return "pending";
  }
}

function showFlash(message, isError = false) {
  flash.textContent = message;
  flash.style.color = isError ? "#b91c1c" : "#4a6359";
}

function closeDrawer() {
  drawer.classList.remove("open");
  drawer.setAttribute("aria-hidden", "true");
  activeDrawerTask = null;
}

function openDrawer(meta, content, requestId = null) {
  drawerMeta.textContent = meta;
  drawerResult.innerHTML = renderMarkdown(content || "(空结果)");
  drawerAudit.innerHTML = "";
  drawerTimeline.innerHTML = "";
  activeDrawerTask = requestId;
  drawer.classList.add("open");
  drawer.setAttribute("aria-hidden", "false");
  renderDrawerTimeline(requestId);
}

function renderDrawerTimeline(requestId) {
  if (!requestId) {
    drawerTimeline.innerHTML = "";
    return;
  }
  const task = tasks.find((item) => item.requestId === requestId);
  if (!task || !Array.isArray(task.history) || task.history.length === 0) {
    drawerTimeline.innerHTML = `<div class="timeline-title">Timeline</div><div>暂无时间线记录。</div>`;
    return;
  }
  const html = task.history
    .slice()
    .reverse()
    .map((item) => `<div class="timeline-item"><div>${escapeHtml(item.at || "-")}</div><div>${escapeHtml(item.status || "-")} / ${escapeHtml(item.stage || "-")}</div></div>`)
    .join("");
  drawerTimeline.innerHTML = `<div class="timeline-title">Timeline</div>${html}`;
}

async function retryTask(requestId) {
  const source = tasks.find((item) => item.requestId === requestId);
  if (!source || !source.task) {
    showFlash("未找到可重试的任务。", true);
    return;
  }

  const retryKey = source.requestKey
    ? `${source.requestKey}-retry-${Date.now()}`
    : `retry-${Date.now()}`;

  try {
    const response = await fetch("/api/agent/run-async", {
      method: "POST",
      headers: { "Content-Type": "application/json; charset=UTF-8" },
      body: JSON.stringify({ task: source.task, requestKey: retryKey })
    });
    const data = await response.json().catch(() => ({}));
    if (!response.ok) {
      throw new Error(data.error || "重试提交失败");
    }

    upsertTask({
      requestId: data.requestId,
      task: source.task,
      requestKey: retryKey,
      status: "PENDING",
      currentStage: "QUEUED",
      createdAt: new Date().toISOString(),
      failureReason: null,
      traceId: null
    });

    showFlash(`重试任务已提交，requestId: ${data.requestId}`);
  } catch (error) {
    showFlash(`重试失败: ${error.message}`, true);
  }
}

function exportTasks() {
  const payload = {
    exportedAt: new Date().toISOString(),
    version: "1.0",
    tasks
  };

  const blob = new Blob([JSON.stringify(payload, null, 2)], { type: "application/json" });
  const url = URL.createObjectURL(blob);
  const anchor = document.createElement("a");
  anchor.href = url;
  anchor.download = `agent-workflow-tasks-${Date.now()}.json`;
  anchor.click();
  URL.revokeObjectURL(url);
  showFlash("任务记录已导出。");
}

async function importTasks(event) {
  const file = event.target.files && event.target.files[0];
  if (!file) {
    return;
  }

  try {
    const text = await file.text();
    const data = JSON.parse(text);
    if (!data || typeof data !== "object") {
      throw new Error("文件不是有效对象");
    }
    if (data.version && String(data.version) !== "1.0") {
      throw new Error(`不支持的版本: ${data.version}`);
    }

    const imported = Array.isArray(data.tasks) ? data.tasks : [];
    if (imported.length === 0) {
      showFlash("导入文件中没有任务记录。", true);
      return;
    }

    const valid = imported.filter((item) => item && item.requestId).map(normalizeTask);
    if (valid.length === 0) {
      showFlash("导入文件中没有可识别的 requestId 记录。", true);
      return;
    }

    openImportModal(valid);
  } catch (error) {
    showFlash(`导入失败: ${error.message}`, true);
  } finally {
    importInput.value = "";
  }
}

function openImportModal(imported) {
  const existing = new Set(tasks.map((item) => item.requestId));
  const updates = imported.filter((item) => existing.has(item.requestId));
  const inserts = imported.filter((item) => !existing.has(item.requestId));
  const previewItems = imported.slice(0, 12).map((item) => {
    const action = existing.has(item.requestId) ? "覆盖" : "新增";
    return `<li>[${action}] ${escapeHtml(item.requestId)} / ${escapeHtml(item.status || "UNKNOWN")} / ${escapeHtml(item.currentStage || "-")}</li>`;
  }).join("");

  pendingImportTasks = imported;
  importSummary.textContent = `待导入 ${imported.length} 条：新增 ${inserts.length}，覆盖 ${updates.length}。`;
  importPreview.innerHTML = `<ul>${previewItems}</ul>${imported.length > 12 ? `<div>... 其余 ${imported.length - 12} 条省略</div>` : ""}`;
  importModal.classList.add("open");
  importModal.setAttribute("aria-hidden", "false");
}

function closeImportModal() {
  importModal.classList.remove("open");
  importModal.setAttribute("aria-hidden", "true");
  pendingImportTasks = null;
}

function confirmImportTasks() {
  if (!Array.isArray(pendingImportTasks) || pendingImportTasks.length === 0) {
    closeImportModal();
    return;
  }

  let inserted = 0;
  let updated = 0;
  for (const item of pendingImportTasks) {
    const action = mergeTask(item);
    if (action === "inserted") {
      inserted += 1;
    } else {
      updated += 1;
    }
  }

  persistAndRefresh();
  closeImportModal();
  showFlash(`导入完成：新增 ${inserted}，覆盖 ${updated}。`);
}

async function copyDrawerResult() {
  const text = drawerResult.innerText || "";
  if (!text.trim()) {
    showFlash("当前没有可复制的结果内容。", true);
    return;
  }
  try {
    await navigator.clipboard.writeText(text);
    showFlash("结果已复制到剪贴板。");
  } catch {
    showFlash("复制失败，请手动选择文本复制。", true);
  }
}

async function refreshOne(requestId, refreshDrawer = false) {
  try {
    const response = await fetch(`/api/agent/status/${encodeURIComponent(requestId)}`);
    const data = await response.json().catch(() => ({}));
    if (!response.ok) {
      throw new Error(data.error || "状态查询失败");
    }
    upsertTask({
      requestId: data.requestId,
      traceId: data.traceId,
      status: data.status,
      currentStage: data.currentStage,
      failureReason: data.failureReason,
      createdAt: data.createdAt
    });
    await fetchAgentPipeline(requestId, false);
    if (refreshDrawer && activeDrawerTask === requestId) {
      renderDrawerTimeline(requestId);
      const task = tasks.find((item) => item.requestId === requestId);
      if (task) {
        drawerMeta.textContent = `requestId=${requestId} | traceId=${task.traceId || "-"} | status=${task.status || "-"}`;
      }
    }
  } catch (error) {
    showFlash(`状态刷新失败: ${error.message}`, true);
  }
}

async function fetchAgentPipeline(requestId, showError = false) {
  try {
    const response = await fetch(`/api/agent/pipeline/${encodeURIComponent(requestId)}`);
    const data = await response.json().catch(() => ({}));
    if (!response.ok) {
      throw new Error(data.error || "pipeline 查询失败");
    }

    const pipeline = normalizeAgentPipeline(data);
    const idx = tasks.findIndex((item) => item.requestId === requestId);
    if (idx < 0) {
      return null;
    }
    tasks[idx] = {
      ...tasks[idx],
      agentPipeline: pipeline,
      traceId: tasks[idx].traceId || pipeline.traceId || null,
      currentStage: pipeline.currentStage || tasks[idx].currentStage,
      status: normalizeStatus(pipeline.workflowStatus || tasks[idx].status)
    };
    persistTasks();
    render();
    return pipeline;
  } catch (error) {
    if (showError) {
      showFlash(`pipeline 获取失败: ${error.message}`, true);
    }
    return null;
  }
}

async function openAgentNodeDetails(requestId, nodeKey) {
  if (!requestId || !nodeKey) {
    return;
  }

  let task = tasks.find((item) => item.requestId === requestId);
  let pipeline = task && task.agentPipeline ? task.agentPipeline : null;
  if (!pipeline) {
    pipeline = await fetchAgentPipeline(requestId, true);
    task = tasks.find((item) => item.requestId === requestId);
  }
  if (!pipeline) {
    return;
  }

  const node = (pipeline.nodes || []).find((item) => item.key === nodeKey);
  if (!node) {
    showFlash("未找到对应 Agent 节点信息。", true);
    return;
  }

  const meta = `requestId=${requestId} | node=${node.name} | status=${node.status}`;
  const content = [
    `### Agent 节点: ${node.name}`,
    `- key: ${node.key}`,
    `- status: ${node.status}`,
    "",
    "### 输入词",
    node.inputText || "(暂无输入)",
    "",
    "### 输出摘要",
    node.outputText || "(暂无输出)"
  ].join("\n");
  openDrawer(meta, content, requestId);
}

async function fetchResult(requestId) {
  try {
    const response = await fetch(`/api/agent/result/${encodeURIComponent(requestId)}`);
    const data = await response.json().catch(() => ({}));
    if (!response.ok) {
      throw new Error(data.error || "结果查询失败");
    }
    openDrawer(`requestId=${data.requestId} | traceId=${data.traceId || "-"} | status=${data.status || "-"}`, data.result || "(空结果)", requestId);
    await fetchAudit(requestId, false);
  } catch (error) {
    showFlash(`结果获取失败: ${error.message}`, true);
  }
}

async function fetchAudit(requestId, openIfNeeded) {
  try {
    const response = await fetch(`/api/agent/audit/${encodeURIComponent(requestId)}`);
    if (response.status === 404) {
      if (openIfNeeded) {
        openDrawer(`requestId=${requestId} | 审计`, "暂无审计记录。", requestId);
      }
      if (activeDrawerTask === requestId) {
        drawerAudit.innerHTML = `<div class="audit-title">Audit</div><div>暂无审计记录。</div>`;
      }
      return;
    }

    const data = await response.json().catch(() => ({}));
    if (!response.ok) {
      throw new Error(data.error || "审计查询失败");
    }

    const summary = data.summary || "(无摘要)";
    const hitRules = Array.isArray(data.hitRules) && data.hitRules.length > 0 ? data.hitRules.join(", ") : "-";
    const suggestions = Array.isArray(data.suggestions) && data.suggestions.length > 0 ? data.suggestions.join(" | ") : "-";
    const meta = `requestId=${data.requestId || requestId} | traceId=${data.traceId || "-"} | auditStatus=${data.status || "-"}`;

    if (openIfNeeded) {
      openDrawer(meta, summary, requestId);
    }

    if (activeDrawerTask === requestId) {
      drawerAudit.innerHTML = `
        <div class="audit-title">Audit</div>
        <div>status: ${escapeHtml(data.status || "-")}</div>
        <div>timestamp: ${escapeHtml(data.timestamp || "-")}</div>
        <div>hitRules: ${escapeHtml(hitRules)}</div>
        <div>suggestions: ${escapeHtml(suggestions)}</div>
      `;
    }
  } catch (error) {
    showFlash(`审计获取失败: ${error.message}`, true);
  }
}

function startPolling() {
  if (pollTimer) {
    clearInterval(pollTimer);
  }

  const hasActive = tasks.some((task) => !TERMINAL_STATES.has(task.status));
  if (!hasActive) {
    pollTimer = null;
    return;
  }

  const interval = tasks.length > 5 ? POLL_SLOW_MS : POLL_FAST_MS;
  pollTimer = setInterval(async () => {
    if (pollInFlight) {
      return;
    }
    pollInFlight = true;
    try {
      const pendingIds = tasks
        .filter((task) => !TERMINAL_STATES.has(task.status))
        .map((task) => task.requestId)
        .filter(Boolean);

      for (const requestId of pendingIds) {
        await refreshOne(requestId, activeDrawerTask === requestId);
      }

      const stillActive = tasks.some((task) => !TERMINAL_STATES.has(task.status));
      if (!stillActive && pollTimer) {
        clearInterval(pollTimer);
        pollTimer = null;
      }
    } finally {
      pollInFlight = false;
    }
  }, interval);
}

function renderMarkdown(text) {
  const escaped = escapeHtml(String(text || ""));
  const blocks = escaped
    .split(/\n{2,}/)
    .map((chunk) => chunk.trim())
    .filter(Boolean)
    .map((chunk) => `<p>${chunk.replace(/\n/g, "<br>")}</p>`)
    .join("");
  return blocks || "<p>(空结果)</p>";
}

function escapeHtml(text) {
  return String(text)
    .replace(/&/g, "&amp;")
    .replace(/</g, "&lt;")
    .replace(/>/g, "&gt;")
    .replace(/\"/g, "&quot;")
    .replace(/'/g, "&#039;");
}
