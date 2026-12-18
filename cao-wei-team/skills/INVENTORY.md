# 技能清单与来源（INVENTORY）

第二期「专业能力」的产物：把 11 个角色挂载的每个技能的可获得性、来源与落点讲清楚，让角色能实际调用技能完成工作，而非只是描述工作。

## 来源分类

| 标记 | 含义 | 落点 |
| --- | --- | --- |
| `superpowers` | 官方 Superpowers 技能（本地已有完整实现，已挪入本项目） | `cao-wei-team/skills/superpowers/` |
| `自建` | 曹魏差异化专业技能（完整方法论，本目录） | `cao-wei-team/skills/<name>/` |
| `metaswarm` | MetaSwarm 插件命令 | 已安装，`/metaswarm:*` |
| `openspec` | OpenSpec 命令 + orchestrate-spec-driven-dev 编排 | `openspec` CLI + `superpowers/orchestrate-spec-driven-dev` |
| `项目现有` | 项目 `.codebuddy/skills|agents` 已有，按需引用，不重复复制 | 项目内 |
| `工具` | 外部工具/运行时（需按需安装） | 环境 |

## 角色 → 技能 → 来源

| 角色 | 技能 | 来源 |
| --- | --- | --- |
| 曹操 | brainstorming | superpowers |
| 曹操 | writing-plans | superpowers |
| 曹操 | dispatching-parallel-agents | superpowers |
| 曹操 | verification-before-completion | superpowers |
| 曹操 | metaswarm:prime / metaswarm:start | metaswarm |
| 荀彧 | brainstorming | superpowers |
| 荀彧 | architecture-design | 自建 |
| 荀彧 | codebase-exploration | 自建 |
| 荀彧 | openspec (explore) | openspec |
| 荀彧 | requesting-code-review | superpowers |
| 郭嘉 | technical-design | 自建 |
| 郭嘉 | api-contract-design | 自建 |
| 郭嘉 | database-design | 自建 |
| 郭嘉 | openspec (propose / spec) | openspec |
| 曹仁 | frontend-design | 项目现有 |
| 曹仁 | ui-ux-design | 自建 |
| 曹仁 | figma-use / figma-generate-design | 工具 |
| 曹仁 | browser | 项目现有 |
| 司马懿 | test-driven-development | superpowers |
| 司马懿 | test-strategy | 自建 |
| 司马懿 | test-case-generation | 自建 |
| 司马懿 | systematic-debugging | superpowers |
| 司马懿 | verification-before-completion | superpowers |
| 司马懿 | playwright | 工具 |
| 张辽 | writing-plans | superpowers |
| 张辽 | task-decomposition | 自建 |
| 张辽 | openspec-tasks | openspec |
| 张辽 | task-management | 项目现有 / metaswarm bd |
| 徐晃 | dispatching-parallel-agents | superpowers |
| 徐晃 | using-git-worktrees | superpowers |
| 徐晃 | executing-plans | superpowers |
| 徐晃 | subagent-driven-development | superpowers |
| 徐晃 | systematic-debugging | superpowers |
| 许褚 | test-driven-development | superpowers |
| 许褚 | executing-plans | superpowers |
| 许褚 | systematic-debugging | superpowers |
| 许褚 | performance-optimization | 项目现有 |
| 典韦 | test-driven-development | superpowers |
| 典韦 | executing-plans | superpowers |
| 典韦 | systematic-debugging | superpowers |
| 典韦 | api-contract-design | 自建 |
| 夏侯惇 | executing-plans | superpowers |
| 夏侯惇 | test-driven-development | superpowers |
| 夏侯惇 | verification-before-completion | superpowers |
| 夏侯惇 | frontend-design | 项目现有 |
| 张郃 | codebase-exploration | 自建 |
| 张郃 | impact-analysis | 自建 |
| 张郃 | systematic-debugging | superpowers |
| 张郃 | legacy-compatibility | 自建 |
| 张郃 | using-git-worktrees | superpowers |

## Superpowers（已挪入，14 个）

本地已有完整实现，已复制到 `cao-wei-team/skills/superpowers/`；其中 3 个本地缺失，已补齐：

| Skill | 来源 |
| --- | --- |
| brainstorming | 补齐（超级能力官方方法论） |
| writing-plans | 本地挪入 |
| executing-plans | 远程获取原文 |
| dispatching-parallel-agents | 补齐 |
| test-driven-development | 本地挪入 |
| systematic-debugging | 本地挪入 |
| using-git-worktrees | 本地挪入 |
| verification-before-completion | 本地挪入 |
| subagent-driven-development | 本地挪入 |
| finishing-a-development-branch | 本地挪入 |
| requesting-code-review | 本地挪入 |
| receiving-code-review | 本地挪入 |
| using-superpowers | 本地挪入 |
| orchestrate-spec-driven-dev | 本地挪入（OpenSpec × superpowers 编排） |

## 曹魏自建专业 Skill（15 个，完整方法论）

`cao-wei-team/skills/<name>/SKILL.md`，每个含：触发条件、前置、步骤、输入输出、复用现有资源、门禁、常见错误。

architecture-design · codebase-exploration · technical-design · api-contract-design · database-design · ui-ux-design · page-flow-audit · test-strategy · test-case-generation · impact-analysis · task-decomposition · parallel-task-scheduling · integration-verification · legacy-compatibility · code-quality-audit

## 项目现有技能（按需引用，不重复复制）

项目 `.codebuddy/skills/` 已有 300+ 技能，自建 skill 在「复用现有技能」表中指向它们。高频引用：

api-design · architecture-review · architecture-decision-records · change-impact · code-review · coding-standards · database-migrations · design-system · blueprint · plan-canvas · contract-first · error-handling · frontend-design-direction · frontend-a11y · parallel-execution-optimizer · inherit-legacy-style · brownfield-retrospective · delivery-gate · click-path-audit · browser-qa

对应 Agent：code-explorer · architect · code-architect · database-reviewer · code-reviewer · code-simplifier · performance-optimizer · e2e-runner · security-reviewer

## 待装工具

| 工具 | 用途 | 装法 |
| --- | --- | --- |
| Playwright | E2E / 视觉验证 | `npx playwright install chromium` |
| BEADS `bd` | 任务/依赖跟踪（MeteSwarm 骨架） | 见 metaswarm README |
| GitHub `gh` | PR 自动化 | 官网安装 |

## 如何调用

1. 角色 Agent 的 frontmatter `skills` 列出其挂载技能。
2. 运行时优先用 `metaswarm:prime` 装载项目知识，再按阶段挂载 superpowers 过程技能（brainstorming → writing-plans → executing-plans → TDD → 验证）。
3. 自建专业 skill 提供职责专属方法，内部再次指向项目现有 skill/Agent（不再重复造轮子）。
4. 阶段流转与状态由 `../COMMAND.md` 军令系统 + `state/stage-state.json` 统一调度。