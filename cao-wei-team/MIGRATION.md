# 迁移指南（MIGRATION）

把「曹魏全明星 AI 研发组织」搬到新项目的可复用手册。核心结论一句话：**只搬 `cao-wei-team/` 一个目录即自包含可用**，其余依赖要么全局自动可用，要么可选增强。

## 一、资产清单与归属

| 资产 | 归属 | 迁移动作 |
| --- | --- | --- |
| `cao-wei-team/` | 曹魏团队本体（agents + skills/superpowers + 15 自建 skill + shared + workflows + templates + ORCHESTRATION + COMMAND + MIGRATION） | **必搬**（唯一核心） |
| `~/.codebuddy/skills/`（用户级） | 全局：superpowers 全套 + 前端/行业 skill（100+） | 不用搬，自动可用 |
| metaswarm 插件 | 全局插件（`/metaswarm:*`） | 不用搬，自动可用 |
| OpenSpec / `orchestrate-spec-driven-dev` | 已在 `cao-wei-team/skills/superpowers/` 内 | 不用搬 |
| `.codebuddy/`（ECC 套件） | 项目级：343 skills + 72 agents，独立安装 | **可选**（见「二、增强」） |
| `.beads/` | BEADS 任务数据库 | 新项目重建（`bd init`），不搬旧库 |
| `.metaswarm/` | metaswarm 项目配置 | 新项目重跑 setup，不搬 |
| `.git/`、`.claude/`、`.cursor/`、`.qoder/`、`.ai-team/`、`.vscode/` | 各 IDE/工具配置 | 按需，不属曹魏团队 |

## 二、核心迁移（三步）

在新项目根目录：

```bash
# 1. 复制自包含本体
cp -r /path/to/cao-wei-team ./cao-wei-team

# 2. 初始化任务追踪（BEADS 是 git-native，需先有 git 仓库）
git init
bd init

# 3. 重置上一项目的运行状态
#    编辑 cao-wei-team/state/stage-state.json：
#      - currentStage → "requirement", status → "idle"
#      - stages.* → "pending", beads.epicId → null, beads.taskMap → {}
#      - tasks → [], activeAgents → [], blockers → [], rollbackLog → []
#      - nextAction → 等待首个需求
```

完成后即可从「阶段 1 · 需求分析」开跑：`/metaswarm:start-task <需求描述>`，或按 `ORCHESTRATION.md` 手动建 epic。

## 三、可选增强

### 3.1 补 ECC 工程能力

曹魏 15 个自建 skill 的「复用现有技能」表引用了约 30 个 ECC 项目级 skill（`api-design`、`architecture-review`、`change-impact`、`code-review`、`database-migrations`、`design-system`、`blueprint` 等）。

- **曹魏本体不依赖它们也能跑**：每个自建 skill 已把「步骤 + 门禁 + 常见错误」写完整，ECC skill 只是深度参考。
- 新项目想要这些能力，二选一：
  1. 在新项目重装 ECC（`.codebuddy/` 自带 `install.js`/`install.sh` 与 `uninstall.js`/`uninstall.sh`）。
  2. 把常用 ECC skill 目录拷贝进 `cao-wei-team/skills/ecc/<name>/`，随团队一起分发。

### 3.2 复刻知识库结构

metaswarm 的知识库空结构（用于 `bd remember` 与 `/metaswarm:prime`）：

```bash
mkdir -p .beads/knowledge
# 复制 metaswarm 插件 knowledge/*.jsonl 空模板（patterns/gotchas/decisions/anti-patterns/…）
```

### 3.3 视觉验证

需要 UI 截图评审时：`npx playwright install chromium`。

## 四、清理建议（当前 wei 目录）

| 路径 | 能否删 | 说明 |
| --- | --- | --- |
| `.codebuddy/` | 看需求 | 是 ECC 套件，非曹魏团队；弃用 ECC 可用其 `uninstall` 卸载 |
| `.venv/`、`.pytest_cache/`、`.ruff_cache/`、`__pycache__/` | 可删 | Python 运行时与缓存，会自动重建 |
| `.beads.gate.lock` | 可删 | 空锁文件 |
| `.git/`、`.beads/`、`.metaswarm/` | 保留 | 运行状态；搬到新项目后在这里可清空 |
| `.claude/`、`.cursor/`、`.qoder/`、`.ai-team/`、`.vscode/`、`.github/` | 按需 | 各工具/CI 配置，与曹魏团队无关 |

## 五、一句话总结

- **自包含资产**：`cao-wei-team/`（一个目录搬走即完整）。
- **全局自动可用**：metaswarm 插件、superpowers、用户级 skill。
- **项目级重建**：`.beads/`（`bd init`）、`.metaswarm/`（重跑 setup）。
- **可选增强**：ECC（`.codebuddy/`）。