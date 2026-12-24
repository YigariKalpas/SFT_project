# 递点 DiDian · Web 前端工程壳（D 组 · W1 启动前置）

> 状态：**W1 工程壳完成**（登录页壳 + 三角色路由骨架 + 角色守卫 + Mock 演示）。
> 业务页面尚未实现：除登录页外的 21 条路由当前都渲染同一个「工程壳占位页」，由后续 I-14 / I-26 / I-37 / I-44 逐步替换。
> 依据：`docs/09-界面设计规约.md` §2–§4、`docs/08-接口约束规约.md`、`docs/06-实施计划与Issue分工.md`。

## 1. 技术栈

| 依赖 | 版本（package-lock 锁定） | 用途 |
| --- | --- | --- |
| Vue | 3.5.48 | 组合式 API / `<script setup>` |
| Vite | 6.4.6 | 开发服务器与生产构建 |
| Element Plus | 2.14.10 | UI 组件库（含 `@element-plus/icons-vue`） |
| Vue Router | 4.6.5 | **hash 路由**，路径与 `09 §3.2` 原型路由一致 |
| Axios | 1.23.0 | 统一请求封装、Bearer Token、错误码归一 |

需要 Node.js 20.19+（本次在 Node **24.16.0** 验证）。

## 2. 快速开始

在仓库根目录执行：

```powershell
cd code/frontend
npm install
npm run dev
```

浏览器打开 <http://127.0.0.1:5173/#/login>。生产构建：

```powershell
npm run build       # 输出 dist/
npm run preview     # 本地预览 dist（默认 http://127.0.0.1:4173）
```

> 构建通过即 W1 工程壳的硬性验收。`dist/`、`node_modules/` 不提交版本库。

## 3. Mock 先行 / 切到真实接口

- **默认是 Mock 模式**（`VITE_USE_MOCK` 未设置时按 `true` 处理）：登录、注册都由 `src/api/mock.js` 在浏览器内完成，不请求后端、不写数据库，因此 `main` 上 I-10 仍为 `TODO` 时也能完整走查登录页、角色守卫与退出。
- 登录页的三个演示按钮（学生 `student1` / 骑手 `rider1` / 站长 `station1`）会自动填入演示账号并执行登录；也可以手工输入。
- 种子账号与 `data-h2.sql` 一致，初始口令均为 `Dd#123456`。Mock 还模拟了连续 5 次口令错误锁定 10 分钟（`429 / 1003 / data.retryAfterSeconds`）。
- Mock 注册仅允许 `STUDENT`；注册账号只保存在当前页面的内存中，**刷新即重置**，且不持久化口令。Mock 不可用于生产认证。
- 切真实接口：复制 `.env.example` 为 `.env.local`，设置 `VITE_USE_MOCK=false`。开发服务器会把 `/api` 代理到 `http://127.0.0.1:8080`；如后端地址不同请同步改 `vite.config.js` 的 `server.proxy`。真实登录/注册接口当前在 `main` 仍是 `TODO(I-10)`（HTTP 500 / code 5000），页面会给出明确提示；待 I-10 合入后无需改前端调用路径。

## 4. 路由（对照 `docs/09 §3.2`）

路由模式：**hash**（`createWebHashHistory`），与原型 `#/...` 一致。

| 角色 | 路由 | UI | 页面 | 当前实现 |
| --- | --- | --- | --- | --- |
| 公共 | `/login` | UI-01 | 登录 / 注册 | ✅ 登录页壳（Mock 可登录/注册） |
| 学生 | `/s-home` | UI-02 | 任务（默认页） | 占位页 |
| 学生 | `/s-publish` | UI-03 | 发布代取（仅从任务页入口进入，不放顶部导航） | 占位页 |
| 学生 | `/s-tasks` | UI-04 | 我的任务 | 占位页 |
| 学生 | `/s-parcels` | UI-05 | 我的包裹 | 占位页 |
| 学生 | `/s-messages` | UI-06 | 消息 | 占位页 |
| 学生 | `/s-me` | UI-07 | 我的 / 地址簿 / 骑手申请 | 占位页 |
| 骑手 | `/r-dispatch` | UI-08 | 派发清单（默认页） | 占位页 |
| 骑手 | `/r-progress` | UI-09 | 进行中 | 占位页 |
| 骑手 | `/r-today` | UI-10 | 今日进度 | 占位页 |
| 骑手 | `/r-workdays` | UI-11 | 本月有效日 | 占位页 |
| 骑手 | `/r-settlement` | UI-12 | 结算 | 占位页 |
| 骑手 | `/r-messages` | UI-06 | 消息（共用） | 占位页 |
| 骑手 | `/r-me` | UI-13 | 我的 | 占位页 |
| 站长 | `/st-inbound` | UI-14 | 入库（默认页） | 占位页 |
| 站长 | `/st-slots` | UI-15 | 库位（推荐库位/上架列表） | 占位页 |
| 站长 | `/st-pickup` | UI-16 | 取件 | 占位页 |
| 站长 | `/st-overdue` | UI-17 | 滞留 | 占位页 |
| 站长 | `/st-batches` | UI-18 | 批次 | 占位页 |
| 站长 | `/st-riders` | UI-19 | 用户 / 骑手审核 | 占位页 |
| 站长 | `/st-stats` | UI-20 | 统计（本期顺延） | 占位页 |
| 站长 | `/st-workdays` | UI-21 | 有效日（从统计页入口进入，不放顶部导航） | 占位页 |

- 未登录访问任意受保护路由 → 重定向 `/login?redirect=<原路径>`；
- 已登录访问 `/login` → 自动回到本角色默认页；
- 角色与目标路由不匹配 → Element Plus 提示「当前账号无此权限」并回本角色首页（`09 §1`、`08 §6`）；
- `ADMIN` 在本工程壳中复用站长视图的路由与导航（`08 §6` 允许 ADMIN 访问站长接口）。
- 占位页的「计划归属」只作导航提示；`后续迭代` 表示尚未对应到具体 Issue，不改变各 Issue 的正式范围。

## 5. 目录结构

```text
code/frontend/
├─ package.json / package-lock.json   依赖与锁定版本
├─ vite.config.js                     @ 别名、/api 开发代理
├─ index.html
├─ .env.example                       Mock / 真实接口切换样例
├─ src/
│  ├─ main.js / App.vue              入口（Element Plus、图标、路由）
│  ├─ styles/tokens.css               09 §2.1 设计 token
│  ├─ router/index.js                 全量路由表 + beforeEach 角色守卫
│  ├─ stores/auth.js                  token/role/expiresAt，会话持久化与过期校验
│  ├─ api/http.js                     Axios 实例、Bearer、统一响应与错误码映射
│  ├─ api/auth.js                     接口 (1)(2)：loginApi / registerApi
│  ├─ api/mock.js                     仅演示用的内存 Mock（含 5 次锁定）
│  ├─ views/auth/LoginView.vue        UI-01 登录/注册壳（对应 09 §4.1）
│  └─ components/
│     ├─ MainLayout.vue               三角色顶部导航、当前角色、退出
│     └─ PlaceholderPage.vue          未实现页面的统一占位（显示 UI 编号/路由/计划）
```

## 6. 接口与口径

- 登录：`POST /api/auth/login` 入参 `{username,password}`，出参 `{token,role,expiresIn}`（默认 7200 秒）；Token 保存后后续请求带 `Authorization: Bearer <token>`。
- 注册：`POST /api/auth/register`，公开注册仅 `STUDENT`；用户名 3–32、口令 6–64。
- 统一响应 `{code,msg,data}`：`code=1` 解包 `data`；1003/HTTP 429 读取 `data.retryAfterSeconds` 做倒计时并禁用登录；401/1001 清理会话回登录页。
- W1 只实现工程壳与登录页壳，**不实现**各角色业务页面、不修改后端 Java 业务源码、DDL、种子或 A 的文档正文。

## 7. 验证与回报

W1 三条后端自查与前端构建记录见 `../../qa/W1-启动前置回报-2026-12-24.md`；43 条 TC 与 12 条基线测试的逐条映射见 `../../qa/TC-覆盖映射-2026-12-24.md`。
