# 军令系统 · 调度中枢

曹操拥有全局「军令系统」，是整个组织唯一的调度中枢。其他角色不各自决定下一步找谁，而是由状态文件记录阶段流转，由曹操据此发号施令。

## 一、军令流转

```
用户提交需求
   ↓
曹操：启动需求分析（门禁未过则回退澄清）
   ↓
荀彧：完成业务架构
   ↓
曹操：批准进入设计
   ↓
郭嘉（技术设计）────── 曹仁（UI 设计）
   ↓                    ↓
   └────────┬───────────┘
            ↓
        荀彧审查
            ↓
        曹操批准
            ↓
        张辽拆任务 → 徐晃分配
            ↓
        司马懿 Red Test
            ↓
        开发军团 Green Test
            ↓
        Refactor
            ↓
        司马懿独立验收
            ↓
        曹操最终交付
```

## 二、自动化规则

1. **角色不能随意跳阶段**：曹操不得因用户催促而让开发跳过设计与测试。允许按规模裁剪流程，但必须记录裁剪原因与风险。
2. **并行任务必须有文件所有权**：多个任务若需修改同一核心文件，由徐晃重新排序或指定集成负责人。
3. **发现问题自动回退**：设计问题→回需求/设计；Red Test 不符→回测试设计；Green Test 失败→回开发任务；Refactor 失败→撤销/修复；Review 不过→回开发者修复并重新验证。
4. **不同角色必须独立审查**：郭嘉不能自批自己的技术设计；曹仁不能自证业务流程完整；开发者不能自宣 QA 通过；徐晃不能凭口头汇报确认集成成功。
5. **所有阶段必须保存状态**：阶段态写入 `state/stage-state.json`，任务态写入 BEADS（`bd` CLI，git-native）。双轨通过 `beads.epicId` + `beads.taskMap` 关联，保证上下文切换、中断、恢复后能从正确位置继续调度。

## 三、状态文件

状态的真相来源是「双轨」：

- **阶段态** `state/stage-state.json`：7 阶段粗粒度流转 + `beads` 关联 + `tasks[]` 任务队列 + `rollbackLog` 回退记录 + `session` 恢复点。唯一阶段真相来源，仅曹操有权写。
- **任务态** BEADS（`.beads/beads.db` + `issues.jsonl`）：每个子任务的细粒度状态（`open|in_progress|blocked|closed` + label）。由曹操创建/派发，角色更新各自任务。

两者通过 `stage-state.json` 的 `beads.epicId`（一次需求 = 一个 BEADS epic）与 `beads.taskMap`（曹魏任务 id ↔ bd 任务 id）关联。任何角色进入/退出阶段前，必须由曹操更新阶段态。

```json
{
  "project": "example-project",
  "currentStage": "design",
  "status": "in_progress",
  "stages": {
    "requirement": "completed",
    "design": "in_progress",
    "planning": "pending",
    "red_test": "pending",
    "green_test": "pending",
    "refactor": "pending",
    "review_verify": "pending"
  },
  "activeAgents": ["guo-jia", "cao-ren"],
  "blockers": [],
  "nextAction": "等待接口和原型设计完成"
}
```

## 四、门禁定义

每个阶段只有一个明确的「门禁」，满足才允许进入下一阶段。各阶段的门禁条件见 `workflows/` 与 `README.md` 阶段表。门禁放行前必须同时具备：该阶段 `## 提问参考` 指向的 BMAD 原文、`Done when` 证据、`Open questions` 清单，以及 `$DECISIONS_PATH` 更新；所有路径变量来自 `ORCHESTRATION.md` 的 `specEnv`，不写固定仓库。

## 五、调度协议

- **只有曹操**有权批准进入下一阶段、暂停、返工与最终交付。
- 进入任何阶段前先完成 `ORCHESTRATION.md` 的 OpenSpec 环境探测；产物只写探测到的 `$CHANGE_DIR`。
- 所有 `openspec` CLI 调用使用 `$OPENSPEC_STORE_ARGS`，不硬编码 store。
- 用户侧提问采用单入口：需求与门禁由曹操或当前对外角色提出；专业角色只提交 Question Pack。
- 角色之间需要协作时，通过曹操协调；跨端权威产物按目标 schema 的单一写者规则处理。
- 任务分派与阶段交接必须携带 `$QUESTION_CONTEXT_PATH`，不得让下游角色重复询问用户已回答的问题。
- 遇到阻断，一律先写入 `state/stage-state.json` 的 `blockers`，再由曹操组织相关角色解决。
- 每个阶段结束，负责角色按公共报告格式（见 `shared/communication-protocol.md`）汇报，状态由曹操更新。

## 六、任务态状态机（BEADS）

任务细粒度状态由 BEADS 追踪，状态机为：

```
open → in_progress → closed
          ├─ 阻塞 → blocked (+ label waiting:human | waiting:ci)
          ├─ 失败 → open (+ label agent:failed) → 重试 ≤ maxRetries，否则升级曹操
          └─ 交付 → review（司马懿/徐晃独立复核通过后才 closed）
```

## 七、失败回退与恢复

- **回退**：设设冲突→回设计；Red 不符→回测试设计；Green 失败→回开发任务（`retries++`）；Refactor 失败→撤销/修复；Review 不过→回开发者修复重验。
- **升级**：`retries >= maxRetries`、或同一 blocker 复发/有争议、达 metaswarm 的 10 轮上限 → 停止自动回退，`label waiting:human` + 写入 `blockers`，交曹操人工裁决。
- **恢复**：中断后曹操按 `ORCHESTRATION.md`「上下文恢复协议」——读 `stage-state.json` → `bd list`/`bd ready`/`bd blocked` → `/metaswarm:prime` → 从首个未完成任务续跑。

完整命令序列、阶段 ↔ BEADS 映射、初始化步骤见本文件同级的 `ORCHESTRATION.md`。