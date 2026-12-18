# 阶段 03 · 计划

## 参与角色

曹操 + 张辽 + 徐晃 + 司马懿

## 目标

将已确认设计转化为有序、可跟踪、可验收的执行计划。

## 分工

- **张辽**：拆分任务、设置负责人、制定执行顺序。
- **徐晃**：识别依赖、分析并行度、分配开发人员。
- **司马懿**：制定测试计划和测试优先级。
- **曹操**：确认任务范围、资源分配和执行计划。

## 提问参考

提问细节以 `../reference/bmad/` 原文为准，不在此重写。

- 原文：`forge-idea/SKILL.md`、`doc-templates/template-decision-record.md`、`doc-templates/rubric-planning.md`、`brainstorming/references/converge.md`
- 起步问题：按 `forge-idea/SKILL.md:86-94` 一次一问、依赖序，先问“第一刀切哪块能最早拿到反馈”。
- 收敛方法：按 `brainstorming/references/converge.md:11-18` 选 MoSCoW / Impact–Effort，不向用户倾倒方法菜单。
- Done when：每项任务有负责人、输入、输出、依赖、验收证据和 `questionContext`；偏离与未决写入 `$DECISIONS_PATH` 的 Open。

## OpenSpec 落点

产物写入 `$CHANGE_DIR`，任务按目标 schema 的端侧文件拆分；没有对应端文件时写入 `reports/`。

- 后端任务：`tasks/backend.md` 或 `tasks/backend-<组>.md`
- 前端任务：`tasks/frontend.md`
- 测试任务：`tasks/test.md`
- 执行计划：`reports/execution-plan.md`
- 资源分配：`reports/allocation.md`
- 提问与决策：`reports/question-context.md`、`reports/decisions.md`

## 产出

本阶段不再写入曹魏本地过程目录；产物见 `## OpenSpec 落点`。

## 门禁

每项任务都有负责人、输入、输出、依赖和验收标准。

## 未通过处理

返回设计或重新拆解，不得将未解决的架构问题交给开发猜测。