# 自动化调度手册（ORCHESTRATION）

第三期交付：把「曹魏 7 阶段」（`state/stage-state.json`）与「任务状态」（BEADS / `bd` CLI，git-native）打通，形成可运行的调度闭环 —— 曹操自动派活、BEADS 持久化任务、失败自动回退、上下文压缩后可从任意点恢复。

## 一、双轨状态

| 轨道 | 载体 | 粒度 | 读写方 |
| --- | --- | --- | --- |
| 阶段态 | `state/stage-state.json` | 7 阶段粗粒度流转 | 曹操独占写，全员只读 |
| 任务态 | BEADS（`.beads/beads.db` + `issues.jsonl`） | 每个子任务细粒度 | 曹操创建/派发；角色更新各自任务 |

两者通过 `stage-state.json` 的 `beads.epicId` 与 `beads.taskMap` 关联：一次需求 = 一个 BEADS epic；epic 下按阶段拆 `task`；`taskMap` 记录「曹魏任务 id ↔ bd 任务 id」。

## 二、阶段 ↔ metaswarm ↔ BEADS 映射

| 曹魏 7 阶段 | metaswarm 阶段 | BEADS 动作 | 门禁 |
| --- | --- | --- | --- |
| 1 需求分析 | Research / brainstorm | `bd create <title> --type epic` | 业务目标/范围/验收明确 |
| 2 设计 | Plan → Plan Review → Design Review | 设计文档落地 `design/`；`--type task` 派郭嘉+曹仁 | 页面/接口/数据/业务无冲突 |
| 3 计划 | Work Unit Decomposition | `bd create` 拆任务 + `bd dep add` 建依赖 | 每任务有负责人/输入/输出/验收 |
| 4 Red Test | TDD 前置 | 司马懿 `--type task` 写测试，先红 | 测试真能证明未实现会失败 |
| 5 Green Test | Orchestrated Execution（IMPLEMENT→VALIDATE→REVIEW→COMMIT） | 开发军团 task 逐条流转 | 测试改绿 + 构建过 + 契约未破坏 |
| 6 Refactor | TDD refactor 环 | 原开发者 task + 回归标签 | 行为不变 + 回归过 |
| 7 Review & Verify | Final Review → PR | 独立复验 → `bd close` epic | 无阻断项 + 构建/测试/集成过 |

## 三、BEADS 任务状态机

BEADS 原生状态 + 自定义 label，构成可在 `bd show` / `bd list` 里追踪的完整状态：

```
open ──运行──▶ in_progress ──做完──▶ closed
   │              │
   │              ├─被阻塞──▶ blocked + label waiting:human | waiting:ci
   │              │              │
   │              │              └─解除──▶ in_progress
   │              └─失败──▶ open + label agent:failed
   │                           │
   │                           ├─重试（次数<=N）──▶ in_progress
   │                           └─超限/复发──▶ 升级曹操（等人工）
   └─被依赖阻塞──▶ blocked（等待 `bd dep` 前驱 closed）
```

常用命令：

```bash
bd create "<标题>" --type task --parent <epic-id>
bd dep add <blocked-task-id> <blocking-task-id>
bd update <task-id> --status open|in_progress|blocked|closed
bd close <task-id> --reason "完成原因"
bd label add <task-id> waiting:human | waiting:ci | agent:failed | review:iteration-N
bd ready --json       # 可开工（无阻塞）任务
bd blocked            # 当前被阻塞任务
bd show <task-id> --json
```

## 四、曹魏任务实体 schema

`stage-state.json` 的 `tasks[]` 项与 BEADS 任务一一对应（`beadsId` 指向 `bd` 任务）：

```json
{
  "id": "task-<stage>-<序号>",
  "beadsId": "bd-xxxx",
  "title": "设计 API 契约",
  "stage": "design",
  "owner": "guo-jia",
  "reviewer": "xun-yu",
  "status": "pending|in_progress|blocked|review|done|failed",
  "dependencies": ["task-..."],
  "fileScope": ["$CHANGE_DIR/design/backend.md", "$CHANGE_DIR/api.md"],
  "artifact": "$CHANGE_DIR/design/backend.md",
  "acceptance": "字段/类型/必填/默认值/错误响应齐全，旧接口兼容",
  "specEnv": {
    "configPath": "openspec/config.yaml",
    "storeRoot": ".",
    "storeId": "",
    "schema": "",
    "changeId": "",
    "changeDir": "openspec/changes/<changeId>",
    "questionContextPath": "openspec/changes/<changeId>/reports/question-context.md",
    "roleGuard": false
  },
  "retries": 0,
  "maxRetries": 3
}
```

`specEnv` 随任务分派和恢复会话一起传递；下游角色不得重复询问用户已回答的问题。

## 四之一、OpenSpec 环境探测（每个需求启动前）

1. 在项目根查找 `openspec/config.yaml`；存在则读取 `schema`、`context`、`rules`，`storeRoot` 默认为 `.`。
2. 项目显式声明外部 store 时，使用声明的路径与 store id；`storeId` 非空才生成 `$OPENSPEC_STORE_ARGS`。
3. 没有 `openspec/config.yaml` 时，先在项目根初始化 OpenSpec 骨架与 `config.yaml`，再继续。
4. 若 `storeRoot/openspec/schemas/<schema>/roles.json` 存在，则启用角色守卫，按曹魏角色到端侧角色映射声明角色；不存在则 `roleGuard=false`。
5. 生成 `changeId` 与 `changeDir`，写入 `specEnv`；之后所有产物只写 `$CHANGE_DIR`。
6. 恢复会话时从 `specEnv.changeDir` 与 `reports/question-context.md` 恢复，不依赖固定仓库路径。

## 五、曹操调度命令序列

### 阶段 1 · 需求分析

```bash
bd create "<需求标题>" --type epic             # 创建 epic，记录 epic id
# 回写 stage-state.json：beads.epicId = <epic-id>，stages.requirement = in_progress
```

曹操 brainstorm 需求（`superpowers/brainstorming`）→ 荀彧确认业务架构 → 曹操判定门禁后 `stages.requirement = completed`。

### 阶段 2 · 设计

```bash
bd create "技术设计：<epic 主题>" --type task --parent <epic-id>   # 郭嘉
bd create "UI 设计：<epic 主题>" --type task --parent <epic-id>    # 曹仁
# 回写 taskMap 与 tasks[]，activeAgents = ["guo-jia","cao-ren"]
```

郭嘉/曹仁并行产出到 `design/`、`design/ui-ux/`，各自 `bd update <id> --status closed`。荀彧独立审查（`architecture-review`）。不通过则 `bd update <id> --status open` + `label agent:failed` 回退。

### 阶段 3 · 计划

```bash
bd create "任务 A" --type task --parent <epic-id>   # 张辽拆分，逐条建
bd dep add <task-B> <task-A>                        # 徐晃标注依赖
# 回写 tasks[]（含 owner、dependency、fileScope、acceptance）
```

有共享文件冲突时，徐晃在 `taskMap` 里标 `fileScope` 所有权，或改串行。

### 阶段 4 · Red Test

```bash
bd create "Red Test：<主题>" --type task --parent <epic-id>   # 司马懿
```

先写测试 → 运行 → 确认失败（未实现则红）。纯新增功能的红是合格；改已有功能须区分基线失败 vs 新需求失败。

### 阶段 5 · Green Test

```bash
# 徐晃派发：许褚/典韦/夏侯惇/张郃 各自 task，独立 worktree
bd update <task-id> --status in_progress   # 开发开工
# 开发者 TDD 转绿 → 徐晃独立 bd 校验（构建/测试/契约）→ adversarial review → commit
bd update <task-id> --status closed
```

**绝不采信角色自报**：徐晃必须自己跑构建/测试，独立于提交者复核。

### 阶段 6 · Refactor

原开发者重构，司马懿持续回归。行为不变 + 回归通过才 `closed`。

### 阶段 7 · Review & Verify

司马懿独立复验覆盖率/回归风险 → 徐晃确认集成 → 荀彧确认无架构偏离 → 曹操拍板交付。

```bash
bd close <epic-id> --reason "交付完成"     # 或按需放行到 PR（gh pr create → /pr-shepherd）
```

### 每次状态变更

曹操更新 `state/stage-state.json`（阶段 + `tasks[]` + `activeAgents` + `nextAction`），并推 `bd export` 保持 BEADS 与 git 同步。

## 六、失败回退协议

| 问题 | 回退动作 | BEADS 标记 |
| --- | --- | --- |
| 设计冲突 | 回需求/设计重设计 | `open` + `agent:failed` 或 `review:iteration-N` |
| Red Test 不合格 | 回测试设计 | `open` |
| Green Test 失败 | 回开发任务重做 | `open` + `agent:failed`，`retries++` |
| Refactor 失败 | 撤销或修复重构 | `open`，必要时 `git revert` |
| Review 不过 | 回开发者修复重验 | `open` + `review:iteration-N` |
| 依赖阻塞 | 等前驱 | `blocked` + `waiting:human` / `waiting:ci` |

**升级规则**：`retries >= maxRetries`、或同一 blocker 复发/有争议时，停止自动回退，`label waiting:human` 并把 `blockers` 写入 `stage-state.json`，交曹操组织人工解决（对应 metaswarm severity-rule：10 轮上限 → 人工）。

## 七、上下文恢复协议

会话中断/压缩后，曹操恢复调度按序：

1. 读 `state/stage-state.json`（阶段 + `session.recoveryHint`）。
2. 若 bd 已初始化：`bd prime`（bd 上下文）+ `bd list --parent <epic-id>` 看任务真实状态。
3. `bd ready --json` 找可开工任务；`bd blocked` 找卡点。
4. 用 `/metaswarm:prime <topic> <files> <work-type>` 装载相关项目知识。
5. 从首个 `in_progress` 或 `open` 任务继续，不要从 `completed` 阶段重来。

## 八、初始化步骤（一次性）

当前状态：`bd v1.3.4`、`gh v2.106.0`、`node v26` 已装齐；但本目录尚未 `git init` / `bd init`（BEADS 需 git 仓库）。

在目标项目根目录执行：

```bash
git init
bd init                 # 创建 .beads/（beads.db + issues.jsonl）
mkdir -p .beads/knowledge   # 复刻 metaswarm 知识库结构（patterns/gotchas/decisions/…jsonl）
/plugin install beads   # 可选：装 beads 插件，开启 bd prime 会话注入
```

> 若组织套用到具体代码项目：先 `cd <项目>` 再执行以上命令，并把 `cao-wei-team/` 整体复制进项目，`state/stage-state.json` 放到项目的 `.metaswarm/` 或保留 `cao-wei-team/state/`。

完成初始化后，从「阶段 1」开跑：`/metaswarm:start-task <需求描述>`，或按本手册第六节命令序列手动建 epic。