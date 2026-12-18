# 阶段 01 · 需求分析

## 参与角色

曹操（+ 荀彧）

## 目标

明确项目目标、业务价值、交付范围与验收边界，确认需求基线。

## 输入

- 用户原始需求

## 步骤

1. 曹操接收用户需求，明确项目目标与业务价值。
2. 荀彧分析业务范围、系统边界和现有架构。
3. 曹操组织需求评审，解决关键疑问。
4. 荀彧输出业务架构与验收边界。
5. 曹操确认需求基线。

## 提问参考

提问细节以 `../reference/bmad/` 原文为准，不在此重写。

- 原文：`agents/bmad-agent-analyst/SKILL.md`（开场）、`facilitate/SKILL.md`、`doc-templates/template-charter.md`、`doc-templates/template-prd.md`
- 起步问题：按 `facilitate/SKILL.md:60-64` 一行开场并接收 brain dump；按 `template-prd.md:36-45` 先问“谁受影响最大、代价是什么”，一次一问。
- 深追问：按 `facilitate/SKILL.md:74-80`；选项必须来自用户原话并标注来源。
- Done when：目标用户、可观察痛点、证据、非目标、验收口径齐全；未确认推断标 `[ASSUMPTION: ...]`，未决问题进入 `Open questions`，决策写入 `$DECISIONS_PATH` 的 Locked/Rejected/Weak points/Open。

## OpenSpec 落点

产物写入 `$CHANGE_DIR`，路径由 `ORCHESTRATION.md` 的 `specEnv` 探测得到，不写曹魏本地过程目录。

- 立项提案：`proposal.md`
- 后端行为规格：`specs/<capability>/backend/spec.md`
- 前端交互规格：`specs/<capability>/frontend/spec.md`
- 测试验收规格：`specs/<capability>/test/spec.md`
- 提问与决策：`reports/question-context.md`、`reports/decisions.md`

## 产出

本阶段不再写入曹魏本地过程目录；产物见 `## OpenSpec 落点`。

## 门禁

业务目标、范围、核心流程和验收标准明确。

## 未通过处理

返回需求澄清，不允许进入设计阶段。