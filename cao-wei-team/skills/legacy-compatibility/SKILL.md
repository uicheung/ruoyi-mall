---
name: legacy-compatibility
description: 历史代码兼容适配。分析旧系统行为、复用已有 API、保证新旧数据转换与回滚，不破坏原有业务。当新功能需与历史代码/第三方接口适配时使用。挂载角色：张郃（主责）。
---

# 历史代码兼容（legacy-compatibility）

## 何时使用

- 新功能要与旧系统、历史代码或第三方接口适配。
- 需要进行新旧数据转换、兼容处理、或数据迁移。

## 前置

1. 先读现有业务代码（复用 `codebase-exploration`）。
2. 查明已有 API 是否可复用，不重复造轮子。

## 步骤

1. **通读历史实现**：基于现有代码而非文档臆测。
2. **追踪调用链**：对不明确的历史行为，先追踪调用链再改。
3. **评估上下游影响**：分析修改对上下游模块的影响（复用 `impact-analysis`）。
4. **设计兼容方案**：复用已有能力，兼容处理新旧数据。
5. **数据迁移回滚**：涉及迁移必须提供回滚方案。
6. **验证新旧流程**：确信新功能不破坏原有业务。

## 输入 / 输出

- **输入**：现有业务代码、新需求。
- **输出**（`implementation/integration/`）：`compatibility-report.md`、`integration-report.md`、`impact-analysis.md`、`regression-report.md`。

## 复用现有技能

| 资源 | 作用 |
| --- | --- |
| `codebase-exploration`（本目录） | 调用链追踪 |
| `impact-analysis`（本目录） | 影响评估 |
| 项目 `inherit-legacy-style` / `brownfield-retrospective` | 历史风格/存量回溯 |
| `superpowers/using-git-worktrees` | 隔离改动 |

## 门禁

不重复创建已有能力；不破坏旧业务；改动影响清晰；数据迁移有回滚方案。

## 常见错误

| 错误 | 纠正 |
| --- | --- |
| 凭文档臆测历史行为 | 追踪真实调用链 |
| 为满足新需求破坏旧逻辑 | 优先兼容，必要时反馈徐晃/荀彧 |
| 迁移无回滚 | 每步迁移可回滚 |