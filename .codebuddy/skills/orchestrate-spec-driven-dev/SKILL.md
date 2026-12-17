---
name: orchestrate-spec-driven-dev
description: Use when starting or working through any OpenSpec change in this repo — including deciding whether a task needs a change, running any opsx command (propose/apply/verify/archive), AND when transitioning between OpenSpec phases (each phase transition requires an explicit skill-mounting checklist per step 3 of this skill). Use when tempted to jump straight to coding, or when you've only been invoking superpowers during the apply/coding phase, or when recovering from context compaction mid-change.
---

# 编排 spec-driven 开发(OpenSpec × superpowers)

## 核心原则

OpenSpec 和 superpowers 是**互补的两层**,不是二选一:

- **OpenSpec** 提供**产物与状态** —— `openspec/changes/<name>/` 下的 proposal / design / tasks / spec delta,是跨 session、跨 subagent、跨 context 压缩都不丢的**持久事实来源**。
- **superpowers** 提供**每一步的思考纪律** —— 何时压测想法、怎么写可执行的计划、怎么 TDD、怎么调试、怎么验收。

**最常见的错误:只在 `apply`(编码)阶段才想起 superpowers。** 价值最大的地方恰恰在编码之前——把想法压测清楚、把 tasks 写到"subagent 拿了就能无歧义执行"。这份 skill 的作用就是:在 spec 生命周期的**每个阶段**挂上对应的 superpowers 技能,并先判定这次改动到底需要多重的流程。

## 第一步:判定重量档(先做这个)

不是每个改动都要建 change、跑全流水线。**过度流程化是这套东西唯一的失败模式。**

| 档位 | 判定标准 | 走法 |
|---|---|---|
| **trivial** | 拼写、单行修正、明确无歧义的小改、纯配置调整;不新增/改变任何 capability | **不建 change**。直接改 + 跑测试/自查。跳过整个 OpenSpec 流程。 |
| **standard** | 单一 capability 的新增或修改;需求清楚;不涉及架构决策 | `opsx:propose`(可不做独立 brainstorm)→ `opsx:apply`(TDD)→ `opsx:verify` → `opsx:archive` |
| **major** | 跨多个 capability、有架构/取舍决策、需求不清、或影响面大 | brainstorm → `opsx:propose`(含完整 design)→ `opsx:apply`(subagent + TDD)→ `opsx:verify`(+ code review)→ `opsx:archive` |

判不准时,**降一档试探**:先当 standard 起手,一旦发现有真正的设计取舍再升到 major。宁可欠流程也不要给琐碎改动套全流水线。

> 走法列里 `opsx:*` 是 OpenSpec 命令;**brainstorm、TDD、subagent、code review、finishing-branch 不是命令,而是下一节要挂载的 superpowers 技能**——具体挂哪个见第二步映射表。

> **"一个 capability"指什么**:OpenSpec 里 `openspec/specs/<capability>/` 下的一个能力单元(如 `bank-account`、`receipt-statement`)。改动落在单个已有能力目录内 → standard;需要新建能力目录、或横跨多个能力目录 → 倾向 major。

## 第二步:阶段 → 技能映射

对 standard / major 档,按当前所处的 OpenSpec 阶段挂对应技能(用 `Skill` 工具 invoke)。**"适用"列标明该行属于哪档**:

| 时机 | OpenSpec | 挂载的 superpowers 技能 | 适用 |
|---|---|---|---|
| 想清楚"做什么/为什么" | `opsx:propose` 之前 | `superpowers:brainstorming` | 仅 major |
| 写 proposal / design / tasks | `opsx:propose`(或 `opsx:continue` 逐个补) | `superpowers:writing-plans`(让 tasks.md 达到可执行标准) | standard + major |
| 隔离环境并行开发 | 实现前 | `superpowers:using-git-worktrees` | 仅当同时开多个 change、或需与主工作区隔离时 |
| 实现 tasks | `opsx:apply` | `superpowers:executing-plans` + `superpowers:test-driven-development`;任务可拆成多个独立子任务时叠加 `superpowers:subagent-driven-development` | standard + major |
| 实现中卡壳/出 bug | `opsx:apply` 途中 | `superpowers:systematic-debugging` | standard + major |
| 校验实现是否符合 spec | `opsx:verify` | `superpowers:verification-before-completion`;外加 code review(见下) | standard + major |
| 归档收尾、合分支 | `opsx:archive` | `superpowers:finishing-a-development-branch` | standard + major |

**关于 code review**:major 档在 verify 阶段**必做**;standard 档默认可跳过,但只要改动碰了钱/权限/对账等高风险逻辑,就升级为必做。发起评审(让另一个 agent 或同事看你的代码)用 `superpowers:requesting-code-review`;当你收到评审意见、要消化并回应时用 `superpowers:receiving-code-review`。自评场景下(spec-driven 常见)由你派 subagent 评审自己的 change,你先 `requesting-code-review` 发起,拿到结果后 `receiving-code-review` 处理反馈——两个都走一遍。

**关于 `opsx:new` 与 `opsx:propose`**:`opsx:propose` 会一次性建 change 并生成 proposal/design/tasks,是常规入口;`opsx:new` 只建 change 并停在第一个 artifact 模板,适合你想手动逐步走(配合 `opsx:continue`)。上表的"`opsx:propose` 之前"泛指两者的起手前。

## 第三步:阶段入口强制核对(每次阶段切换必做,不可跳过)

映射表是 **checklist,不是参考文档**。每进入一个 OpenSpec 阶段(`propose` / `apply` / `verify` / `archive`),必须**显式**做一次核对,产出"本阶段挂哪些 skill"的明确清单。不做核对 = 漏挂载,这是本次 BI-87 漏掉 code review 的直接原因。

### 核对动作(每个阶段入口执行)

1. **说出当前阶段名**:明确"我现在进入 `xxx` 阶段"。
2. **逐行扫映射表**:对每一行判断"本行是否适用本次",适用则列出要 invoke 的 skill 名。
3. **对 code review 单独做高风险判定**(见下),产出"必做/跳过"的显式结论。
4. **写入 TaskCreate**:把本阶段要 invoke 的 skill 列成任务,逐个 invoke 后再开始阶段工作。

> context 压缩后恢复时,**第一件事**是重做当前阶段的入口核对——不要直接接着上一步的代码继续。阶段锚点在压缩中会丢失,必须重新对齐"我在哪个阶段、该挂哪些 skill"。

### code review 高风险判定(verify 阶段入口必做,产出 yes/no)

standard 档 code review 默认可跳过,但**必须显式判定**是否升级为必做。判定不是感觉,是对着清单逐项过:

**命中任一条 → 升级为必做**:
- 改动涉及金额计算、余额取值、对账逻辑本身(不只是展示对账数据)
- 改动涉及权限校验、`@DataScope`、`@HasPermission`、数据可见性
- 改动涉及认证、token、密码、敏感字段加解密
- 改动涉及数据库 schema(Flyway 脚本)、不可逆操作(删除、状态机变更)
- 改动涉及对外 DNA 服务契约(改了 idl / pubservice 接口签名)
- 改动涉及并发、事务边界、分布式锁
- 改动涉及文件上传/下载、DFS、对外暴露文件内容

**全部不命中 → 可跳过**,但要在 verify 报告里写明"已逐项核对,均不命中,跳过 code review"——留痕,不靠记忆。

> BI-87 教训:对账单查询条件改动当时没过这个判定就跳过了。即使结论是"不涉及对账逻辑本身、仅 WHERE 条件追加、可跳过",也必须把判定过程写出来,而不是直接跳过。

## 粘合点:change 就是 subagent 的事实来源

`subagent-driven-development` 和 context 压缩都需要一份"交给下一个执行者的事实"。**这份事实就是 OpenSpec 的 change**(proposal + design + tasks + spec delta)。所以:

- 派 subagent 实现某个 task 时,让它读 `openspec/changes/<name>/` 而不是复述上下文。
- 实现中发现设计问题,**改 design.md / tasks.md**(单一事实来源),不要另开一份笔记。
- context 被压缩后,从 change 目录恢复状态,而不是靠记忆。

## 常见错误

| 错误 | 纠正 |
|---|---|
| 只在 apply 阶段用 superpowers | 编码前的 `brainstorming` + `writing-plans` 才是杠杆最大处;先挂上它们 |
| 给 trivial 改动建 change、跑全流程 | 先判定重量档;trivial 直接改 |
| superpowers 的 plan 和 OpenSpec 的 design.md 各写一份 | `writing-plans` 是用来**约束 design.md / tasks.md 的质量**的纪律,不另起炉灶,避免文档冗余 |
| `verify` 当打勾式走过场 | 挂 `verification-before-completion`,让它成为真正的门禁,不是形式 |
| major 变更跳过 brainstorm 直接 propose | 需求不清 / 有架构取舍时,brainstorm 的产出正是 proposal 的 Why/What |
| 把映射表当参考文档,阶段切换时不显式核对 | 每个阶段入口强制做第三步核对,产出"本阶段挂哪些 skill"清单并写入 TaskCreate |
| code review 的"高风险升级"靠感觉判断或直接跳过判定 | verify 阶段入口必做高风险判定,对着清单逐项过,产出 yes/no 结论并留痕 |
| context 压缩后直接接着写代码 | 压缩恢复第一件事是重做当前阶段入口核对,重新对齐阶段锚点 |
| 用 verify 的一致性校验替代 code review 的质量评审 | 两者维度不同:verify=实现是否匹配 spec,code review=代码是否写得对。不可互替 |

## 与项目约定的关系

用户在 CLAUDE.md / 直接指令中的要求优先级最高。本项目 TDD 是硬要求(见 CLAUDE.md),`apply` 阶段必须 test-first。
