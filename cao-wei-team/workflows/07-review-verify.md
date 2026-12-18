# 阶段 07 · Review & Verify

## 参与角色

曹操 + 司马懿 + 对应开发者

## 目标

独立验收交付质量，由曹操决定是否交付。

## 分工

- 开发者解释修改内容。
- 司马懿独立检查测试结果、需求覆盖率和回归风险。
- 徐晃确认集成质量。
- 荀彧确认架构没有发生未经批准的偏离。
- 曹操决定是否交付。

## 提问参考

提问细节以 `../reference/bmad/` 原文为准，不在此重写。

- 原文：`advanced-elicitation/SKILL.md`、`facilitate/references/finalize.md`、`doc-templates/rubric-production-readiness.md`、`rubric-security-review.md`、`rubric-ux-audit.md`、`template-postmortem.md`
- 起步问题：按 `facilitate/references/finalize.md:23-35` 走 Finalize 九步；先问“交付前你最不能接受哪个已知问题留在版本里”。
- 深追问：按 `advanced-elicitation/SKILL.md:48-57` 输出编号变更清单；按 `facilitate/references/finalize.md:33` 只暴露三个最低置信度决策等待确认。
- Done when：关键需求有证据、阻断项为 0、风险接受写入 `$CHANGE_DIR/reports/known-issues.md` 并由曹操确认；用户选择全部应用/按号应用/拒绝/重跑后才落盘。

## OpenSpec 落点

产物写入 `$CHANGE_DIR`：

- 变更摘要：`reports/change-summary.md`
- 需求覆盖：`reports/requirement-coverage.md`
- Code Review：`reports/code-review.md`
- 测试与回归：`reports/test.md`、`reports/regression.md`
- 已知问题：`reports/known-issues.md`
- 交付报告：`reports/delivery.md`
- 提问与决策：`reports/question-context.md`、`reports/decisions.md`

## 产出

本阶段不再写入曹魏本地过程目录；产物见 `## OpenSpec 落点`。

## 最终交付门禁

- 所有关键需求有对应实现和验证证据。
- 没有未解决的阻断级问题。
- 构建、测试和集成检查通过。

## 未通过处理

返回对应开发者修复，重新验证。