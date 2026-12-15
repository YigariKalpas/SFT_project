## 关联 Issue

Closes #<issue-number>

## 改动内容

- 

## 验证方式（必填）

- [ ] `powershell -NoProfile -ExecutionPolicy Bypass -File code/scripts/mvn.ps1 test` 全绿（当前基线 9 tests / 0 failures）
- [ ] 对应验收标准 / TC 的可复现步骤：
  - 命令 / 测试类：
  - 页面路径（前端）：

## DoD 检查（docs/06 §3.4）

- [ ] 代码已合入的目标分支正确（`feature/<area>` 或 `develop`）
- [ ] 涉及接口：已与 `docs/03-概要设计规约.md` §2.3 编号对齐
- [ ] 涉及表/种子：已同步 `schema.sql` / `schema-h2.sql` 与 `data-h2.sql` / `data-mysql.sql`
- [ ] 环境/口径变化已记录（`docs/07`、`docs/CHANGELOG.md` CN 单）

## 备注

<!-- 风险、回退点、后续 Issue 等 -->
