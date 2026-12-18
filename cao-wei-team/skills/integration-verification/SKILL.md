---
name: integration-verification
description: 集成验证。在模块集成前后运行构建、类型检查与测试，独立验证集成质量与接口契约未被破坏。当多模块集成、或开发者交付后需要验证时使用。挂载角色：徐晃、司马懿。
---

# 集成验证（integration-verification）

## 何时使用

- 多个开发并行产出后集成到一起。
- 开发者交付后，独立验证其是否符合设计与契约。

## 前置

- 集成计划（`engineering/integration-plan.md`）已确认。
- 各开发交付物已到位。

## 步骤

1. **集成前检查**：构建、类型、基础测试。
2. **独立运行验证**：不信任子 Agent 自报，自己跑命令看结果。
3. **契约核对**：检查接口/数据契约是否被破坏。
4. **回归测试**：集成后跑回归，确认无横向破坏。
5. **记录结果**：写 `engineering/integration-report.md`。

## 输入 / 输出

- **输入**：集成计划、各开发交付。
- **输出**：`engineering/integration-report.md`。

## 复用现有技能

| 资源 | 作用 |
| --- | --- |
| `superpowers/verification-before-completion` | 完成前验证 |
| 项目 `delivery-gate` / `verification-loop` | 交付门禁 |
| 项目 `canary-watch` | 发布后验证 |

## 门禁

构建/类型/测试通过；契约未破坏；回归通过；有独立验证证据。

## 常见错误

| 错误 | 纠正 |
| --- | --- |
| 信任子 Agent 的「已通过」 | 独立运行验证 |
| 只测新模块不跑回归 | 集成必须跑回归 |