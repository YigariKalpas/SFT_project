## 关联 Issue

Closes #<issue-number> （I-xx）

<!-- 必填：没有对应 Issue 先开 Issue；纯文档/过程变更可关联 #41 并写 CN 编号 -->

## 背景与目标

<!-- 1–3 句：解决什么问题、为什么现在做；关联 UC / 接口编号 (n) / 表 / TC / 文档章节 -->

## 改动内容

- <文件/模块>：<一句话>（接口编号 (n) / 表 / DTO / 页面 UI-xx）

## 验证方式与证据（必填）

- 命令与结果：
  - `powershell -NoProfile -ExecutionPolicy Bypass -File code/scripts/mvn.ps1 test` → `tests=__, failures=0`（当前基线 12 tests）
  - `code/scripts/smoke.ps1` → 6 项 PASS（如适用）
- 新增/修改测试与 TC：`xxxTest` ↔ `TC-xx`
- 手动步骤/页面路径（截图）：
- 数据/种子核对（如适用）：

<!-- 不能只写「已测试通过」；需可复现的命令/输出/截图 -->

## 影响面（逐项写有/无）

- 接口：无 / 编号 (n) …
- 表/种子：无 / …
- 配置：无 / didian.* …
- 前端：无 / UI-xx …
- 文档/测试：无 / 05、06、08 …
- 跨模块 owner 确认：无 / @账号 …

## 口径与变更单

- 是否触及 03 §2.3 / 04 §5.2·§5.5 / 08 / 06 §2.6：否 / 是（CN-xxx）
- 兼容性：向后兼容 / 仅新增

## 风险与回退

- 风险：
- 回退：`git revert <commit>` / 配置开关 / 数据回滚

## 评审与责任

- Reviewer：@（B/C/D 的 PR 由 @YigariKalpas 批准；A 的 PR 由 B/C/D 任一 review）
- 需要确认的 owner：@

## 后续与限制

- TODO / 后续 Issue：I-xx
- 不在本 PR 的范围：

## 自检（docs/15 §2.3 / §5.1）

- [ ] 非 main/develop 分支提交，PR 目标分支正确（`feature/<area>` 或 `develop`）
- [ ] `mvn.ps1 test` 全绿；`smoke.ps1` PASS（如适用）
- [ ] 已逐项填写 P1–P10；证据可复现
- [ ] 改接口/表/种子/文档已同步，口径变更已走 CN
- [ ] 无敏感信息（口令、Token、密钥、真实个人信息）

<!-- 风险、回退点、后续 Issue 等 -->
