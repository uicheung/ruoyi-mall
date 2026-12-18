# 阶段 06 · Refactor

## 参与角色

原开发者 + 司马懿（徐晃协查）

## 目标

在不改变业务行为的前提下改善代码质量。

## 分工

- 原开发者负责重构。
- 司马懿持续运行回归测试。
- 徐晃检查模块集成和代码变更范围。

## 规则

- 不允许重构期间偷偷加入新功能。
- 重构后必须再次运行相关测试和构建。

## 提问参考

提问细节以 `../reference/bmad/` 原文为准，不在此重写。

- 原文：`advanced-elicitation/SKILL.md`、`advanced-elicitation/assets/methods.csv`、`facilitate/references/finalize.md`
- 起步问题：按 `advanced-elicitation/SKILL.md:30-38` 用冷读者 brief 锁定“行为不变的证据是什么”，一次一问。
- 深追问：方向见 `advanced-elicitation/customize.toml:15-22`；顺手新增的功能只记 Open，不进入本次重构。
- Done when：重构前后行为一致、回归与构建通过、diff 在允许范围；按 `facilitate/references/finalize.md:30-35` 处理假设与开放问题后再放行；证据写入 `$CHANGE_DIR/reports/`。

## OpenSpec 落点

产物写入 `$CHANGE_DIR`：

- 重构记录：`reports/refactor.md`
- 回归报告：`reports/regression.md`
- 提问与决策：`reports/question-context.md`、`reports/decisions.md`

## 产出

本阶段不再写入曹魏本地过程目录；产物见 `## OpenSpec 落点`。

## 门禁

重构前后的业务行为一致，所有相关测试通过。

## 未通过处理

撤销或修复重构，重新验证。