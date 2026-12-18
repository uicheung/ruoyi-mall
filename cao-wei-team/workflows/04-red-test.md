# 阶段 04 · Red Test

## 参与角色

司马懿（主责），许褚 / 典韦（协作）

## 目标

在开发前编写测试，确认测试能真实识别目标功能「尚未实现」的状态。

## 步骤

1. 司马懿根据验收标准编写测试。
2. 许褚、典韦提供核心逻辑的测试边界信息。
3. 司马懿运行测试。
4. 确认测试能因功能尚未实现而失败。
5. 保存测试报告。

## 提问参考

提问细节以 `../reference/bmad/` 原文为准，不在此重写。

- 原文：`forge-idea/SKILL.md`、`advanced-elicitation/assets/methods.csv`、`doc-templates/template-experiment.md`
- 起步问题：按 `forge-idea/SKILL.md:90-94` 先命名歧义，问“失败时应看到什么具体现象”，一次一问。
- 深追问：按 `advanced-elicitation/assets/methods.csv:2-4` 的 Edge Case Sweep / Failure Mode Analysis 补边界。
- Done when：红灯由目标原因造成；新增功能与既有功能基线失败已分离；证据写入 `$CHANGE_DIR/reports/red-test-report.md`，决策写入 `$DECISIONS_PATH`。

## OpenSpec 落点

产物写入 `$CHANGE_DIR`：

- 测试用例：`specs/<capability>/test/spec.md` 或 `reports/test.md`
- Red 测试报告：`reports/red-test-report.md`
- 提问与决策：`reports/question-context.md`、`reports/decisions.md`

## 产出

本阶段不再写入曹魏本地过程目录；产物见 `## OpenSpec 落点`。

## 门禁

测试用例真实有效，能够识别目标功能尚未实现的状态。

> 注意：纯新增功能的测试预期失败是正常的；修改已有功能必须区分原有基线失败与新需求导致的失败，不能把所有红灯都当作合格 Red Test。

## 未通过处理

返回测试设计，重新编写测试。