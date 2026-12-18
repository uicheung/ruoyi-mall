# 交付物规范（artifact-conventions）

统一所有角色的产出目录与文件命名，保证交付物可被定位、检索与验收。

## 一、产出目录归属

| 角色 | 产出目录 |
| --- | --- |
| 曹操 | `project-management/` |
| 荀彧 | `design/architecture/` |
| 郭嘉 | `design/` |
| 曹仁 | `design/ui-ux/` |
| 司马懿 | `quality/` |
| 张辽 | `project-management/` |
| 徐晃 | `engineering/` |
| 许褚 | `implementation/core/` |
| 典韦 | `implementation/infrastructure/` |
| 夏侯惇 | `implementation/features/` |
| 张郃 | `implementation/integration/` |

> 产出目录统一放在具体项目的 `docs/` 下（例如 `docs/design/architecture.md`），本目录中的 `templates/` 提供对应模板。

## 二、命名规范

- 文件用 kebab-case（小写连字符），如 `api-contract.md`、`task-breakdown.md`。
- 架构决策记录用 `ADR-<序号>.md`，序号递增。
- 模板统一以 `-template.md` 结尾。

## 三、交付物三要素

每个交付物必须同时满足：

1. **可定位**：落在规范的产出目录，文件名符合约定。
2. **可验收**：能对照验收标准判断是否完成（含完成条件/门禁）。
3. **带证据**：凡是声称「已验证/已通过」，必须附验证结果。

## 四、模板使用

需要产出某类文档时，复制 `templates/` 下对应模板，替换占位符。禁止交付无结构的自由文本。