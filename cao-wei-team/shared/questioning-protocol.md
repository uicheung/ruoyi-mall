# 提问协议（BMAD 参考版）

本协议的提问细节以 `../reference/bmad/` 中的 BMAD 原文为准；本文件只定义曹魏团队如何使用这些原文，不重写其细节。

## 使用边界

1. `reference/bmad/` 为只读参考目录。原文中的 `{skill-root}`、`uv run`、`_bmad` 等脚本占位符不执行。
2. BMAD 原文保持英文；团队对外输出必须中文，只借用问法、追问判据和收口标准。
3. 不得把 BMAD 的 agent menu 或 Skill 调度搬进曹魏；曹魏仍由曹操按 `COMMAND.md` 调度。

## OpenSpec 边界

1. BMAD 只负责“问清楚”，不决定产物落点；所有规划、设计、任务、测试与验收产物写入当前项目的 OpenSpec change 目录 `$CHANGE_DIR`。
2. OpenSpec 的位置与 schema 由目标项目的 `openspec/config.yaml` 探测得到；没有则先初始化，不硬编码任何仓库路径或 store id。
3. 所有 `openspec` CLI 调用使用 `$OPENSPEC_STORE_ARGS`；只有项目显式声明 store id 时才传 `--store <id>`。
4. 用户问答写入 `$QUESTION_CONTEXT_PATH`，决策写入 `$DECISIONS_PATH`；两者都在 `$CHANGE_DIR/reports/` 下。
5. 若目标 schema 提供 `roles.json` 角色守卫，按 `ORCHESTRATION.md` 的映射声明角色；没有则跳过守卫，不套用其他项目的端侧结构。

## 提问规则

1. **单入口**：需求与门禁由曹操或当前对外角色提问；其他角色只提交 Question Pack。
2. **一轮一问**：每轮只问一个具体问题；多个问题排队，按依赖顺序问。
3. **先反锚后提案**：先问不夹带方案的问题；用户卡住时给 2–3 个具体选项，至少一个意外项，并标注选项来源。
4. **歧义命名**：术语模糊时必须点名歧义并要求精确选择；能在项目文件中查到的事实不要问用户。
5. **记录与收口**：用户回答后复述确认；未确认推断标 `[ASSUMPTION: ...]`；未决问题写入 `Open questions`；决策按 `Locked / Rejected / Weak points / Open` 写入 `$DECISIONS_PATH`。
6. **门禁证据**：每个阶段引用的 BMAD 原文必须落在阶段文件的 `## 提问参考` 中，且该阶段 `Done when` 满足后才允许由曹操放行。

## Question Pack 最小格式

专业角色提交给曹操的问题使用以下格式：

```markdown
## Question Pack
- stage: <阶段编号>
- owner: <角色>
- question: <只问一个具体问题>
- why: <这个问题决定什么>
- options:
  - [来自用户原话] ...
  - [我的提案] ...
  - [意外项] ...
- doneWhen: <满足什么才结束追问>
- blocking: true|false
```
