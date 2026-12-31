# 前端接口快照（docs/api）

`frontend-api-snapshot.json` 是**前端可依赖的接口契约快照**：

- 生成来源：`docs/08-接口约束规约.md` §7 的 28 组接口 + 后端 Controller 实际路由；
- 生成工具：`code/scripts/ci/check-frontend-api.mjs`；
- 校验内容：
  1. 已提交快照与当前 `docs/08` / Controller 是否一致（契约或路由变更必须同步更新快照）；
  2. 当 `code/frontend/` 存在时，扫描前端 `src` 中的 `http.get/post/put/delete/patch`（以及 `axios.*`）静态路径，要求每个调用命中快照。

## 本地命令

```powershell
# CI 使用的检查模式（快照不一致、前端调用未命中均失败）
node code/scripts/ci/check-frontend-api.mjs

# 有意变更接口/路由后更新快照（随同 CN 与其他文档一起提交）
node code/scripts/ci/check-frontend-api.mjs --update

# PowerShell 包装（等价）
powershell -NoProfile -ExecutionPolicy Bypass -File code/scripts/check-frontend-api.ps1
powershell -NoProfile -ExecutionPolicy Bypass -File code/scripts/check-frontend-api.ps1 --update
```

## 当前基线

- 契约组：28；归一化契约路由：44（其中 `(4)` 的 `[/{id}]` 可选路径展开为多条）；
- 后端 Controller：9 个，实际路由 41 条（含 1 条兼容别名 `POST /api/task/batch/run`）；
- `main` 当前尚无 `code/frontend/` 时仅校验契约快照；前端分支合入后自动追加校验前端 HTTP 调用（在 PR #55 分支验证为 11 个调用、11/11 命中）。

> 接口口径冻结后，任何接口、字段、错误码或路由变更仍须先走 CN 单；快照更新是变更落地的一部分，不得单独修改快照绕过校验。
