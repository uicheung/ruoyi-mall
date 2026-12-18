# 阶段 02 · 设计

## 参与角色

荀彧 + 郭嘉 + 曹仁（并行）

## 目标

并行完成技术设计与 UI 设计，由荀彧持续审查业务一致性。

## 并行任务

- **任务 A（郭嘉）**：技术架构、数据库、API、依赖关系 → `design/`
- **任务 B（曹仁）**：页面清单、用户流程、UI 原型、交互规范 → `design/ui-ux/`
- **持续审查（荀彧）**：检查业务一致性、系统边界、数据模型、设计冲突 → `design/architecture/architecture-review.md`

## 审查规则

- 曹仁完成原型后，荀彧检查业务流程。
- 郭嘉完成接口设计后，荀彧检查业务字段。
- 徐晃提前检查接口和前端开发可行性。
- 司马懿提前检查测试可行性。

## 提问参考

提问细节以 `../reference/bmad/` 原文为准，不在此重写。

- 原文：`doc-templates/template-solution-design.md`、`template-arch-spine.md`、`template-api-design.md`、`template-design-direction.md`、`template-ux-system.md`、`advanced-elicitation/SKILL.md`、`advanced-elicitation/assets/methods.csv`、`facilitate/references/finalize.md`
- 起步问题：按 `advanced-elicitation/SKILL.md:28-38` 给冷读者 brief；郭嘉、曹仁、荀彧先提交 Question Pack，由曹操一次一问。
- 深追问：方向见 `advanced-elicitation/customize.toml:15-22`（wrong/missing/premise/simplify/future/other-side）；方法见 `advanced-elicitation/assets/methods.csv`。
- Done when：关键冲突已解决或有 owner 的 Open；评审输出编号变更清单，按 `advanced-elicitation/SKILL.md:48-57` 由用户选择全部应用/按号应用/拒绝/重跑；决策写入 `$DECISIONS_PATH`。

## OpenSpec 落点

产物写入 `$CHANGE_DIR`，各端只写目标 schema 允许的己端文件；无角色守卫时按曹魏角色边界协作。

- 郭嘉：`design/backend.md`、`api.md`（若 schema 支持，后端唯一写者）、`specs/<capability>/backend/spec.md`
- 曹仁：`design/frontend.md`、`specs/<capability>/frontend/spec.md`
- 司马懿：`design/test.md`、`specs/<capability>/test/spec.md`
- 荀彧：`reports/architecture-review.md`
- 决策：`reports/decisions.md`

## 产出

本阶段不再写入曹魏本地过程目录；产物见 `## OpenSpec 落点`。

## 门禁

页面、接口、数据模型、业务逻辑之间不存在未解决的关键冲突。

## 未通过处理

返回需求分析或设计阶段重新设计。