---
name: architecture-design
description: 顶层架构设计。把业务需求转化为系统概览、模块边界、领域模型、数据流与架构决策记录。当需要设计新系统、规划架构、划分模块边界、或评估架构变更时使用。挂载角色：荀彧（首席架构师）。
---

# 架构设计（architecture-design）

## 何时使用

- 需要设计新系统的顶层架构，或规划一次跨模块的架构变更。
- 需要划分模块边界、梳理领域模型与数据流。
- 需要为重大架构决策留痕（ADR）。

不用在：只改单一函数/组件的小改动（直接走实现）。基本方法与 `superpowers/brainstorming`（先压测需求）配合。

## 前置

1. 先 `metaswarm:prime` 加载项目知识。
2. 读现有代码结构（复用 `codebase-exploration`），禁止脱离现有代码凭空设计。
3. 已确认的业务需求基线（来自 01 需求分析阶段）。

## 步骤

1. **现状盘点**：记录现有技术栈、模块划分、已知技术债与约束。
2. **业务领域分析**：从业务出发识别核心业务实体、核心流程、系统边界。
3. **模块边界划分**：为每个模块定义「职责、依赖、对外接口」，检查职责重叠、循环依赖、跨模块耦合。
4. **领域模型**：定义核心实体、实体间关系、状态与状态流转。
5. **数据流**：梳理数据从哪来、经过什么、到哪去。
6. **ADR 记录**：每个重大架构决策写一条 ADR（用 `templates/architecture-template.md`）。
7. **架构评审**：把结果交独立审查（不自我批准）。

## 输入 / 输出

- **输入**：需求基线、现有代码结构认知。
- **输出**（`design/architecture/`）：`system-overview.md`、`architecture.md`、`module-boundaries.md`、`domain-model.md`、`data-flow.md`、`architecture-decisions/ADR-*.md`、`architecture-review.md`。

## 复用现有技能

| 资源 | 作用 |
| --- | --- |
| `metaswarm:prime` | 装载项目知识 |
| `codebase-exploration`（本目录） | 现状盘点 |
| 项目 `architecture-review` / `hexagonal-architecture` | 评审与分层 |
| 项目 `architecture-decision-records` | ADR 规范 |

## 门禁

模块职责无重叠、无循环依赖；业务实体/状态/数据关系完整；异常流程与边界条件已识别；重大决策有 ADR；已通过独立审查。

## 常见错误

| 错误 | 纠正 |
| --- | --- |
| 脱离现有代码凭空设计 | 先盘点现状，优先复用成熟模块 |
| 自己批准自己 | 架构评审需独立角色（荀彧的产出由曹操/司马懿独立审查） |
| 只画框图不定义边界 | 每个模块必须有「职责 + 依赖 + 对外接口」 |