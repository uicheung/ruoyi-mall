# 阶段 05 · Green Test

## 参与角色

许褚 + 典韦 + 夏侯惇 + 张郃（徐晃统一调度）

## 目标

实现功能，使 Red Test 通过，构建通过，接口契约不被破坏。

## 任务分工

| 开发者 | 主要任务 |
| --- | --- |
| 许褚 | 核心复杂业务 |
| 典韦 | 底层模块和基础设施 |
| 夏侯惇 | 基础功能和常规页面 |
| 张郃 | 旧系统适配和业务集成 |

## 执行规则

- 独立任务采用独立工作区（git worktree）。
- 有依赖的任务按依赖顺序执行。
- 开发中遇到设计问题先反馈徐晃；接口问题反馈郭嘉；业务问题反馈荀彧；测试问题反馈司马懿。

## 提问参考

提问细节以 `../reference/bmad/` 原文为准，不在此重写。

- 原文：`facilitate/SKILL.md`、`forge-idea/SKILL.md`、`advanced-elicitation/SKILL.md`、`doc-templates/template-decision-record.md`
- 起步问题：按 `facilitate/SKILL.md:74-76` 不臆造输入；按 `forge-idea/SKILL.md:86-88` 给可反应的具体提案，先问“本次允许改哪些文件和契约”。
- 偏离处理：按 `advanced-elicitation/SKILL.md:48-57` 给三选一：按计划继续 / 改计划并记录 / 停止上报。
- Done when：目标测试通过、构建通过、契约未破坏；所有偏离写入 `$DECISIONS_PATH`，未决进 Open。

## OpenSpec 落点

产物写入 `$CHANGE_DIR`：

- 后端实现记录：`reports/backend.md`
- 前端实现记录：`reports/frontend.md`
- 联调与集成记录：`reports/integration.md`
- 提问与决策：`reports/question-context.md`、`reports/decisions.md`

## 产出

本阶段不再写入曹魏本地过程目录；产物见 `## OpenSpec 落点`。

## 门禁

目标测试通过、构建通过、接口契约没有被破坏。

## 未通过处理

返回对应开发任务修复，重新验证。