# 16 Visual Studio 2026 接入与协作管理说明

> 依据：`README.md`、`docs/06-实施计划与Issue分工.md`、`docs/15-PR与Issue提交反馈规范.md`、本机 Visual Studio Community **2026 18.9.2**（`E:\VS2026`）
> 目的：让助教/队友可直接在 **Visual Studio 2026** 中打开本项目、浏览与编辑文档/代码、执行构建测试与看板刷新，并保持 Git 协作一致。
> 状态：2026-12-20 完成接入（CN-034）；本配置不改变项目技术栈（Java/Maven + Node 看板 + Markdown 文档）。

## 1 接入定位与限制

本项目是 **Java 17 / Spring Boot 3.3 / Maven** 后端 + Node.js 看板生成器 + Markdown 文档，不是 .NET/C++ 项目。Visual Studio 2026 未安装 Java/Maven 项目系统与 Java 调试器，因此采用官方推荐的 **Open Folder + tasks.vs.json** 方式作为主要开发入口：

- **Open Folder（推荐）**：打开 `SFT_project` 根目录；通过 `tasks.vs.json` 在解决方案资源管理器中右键运行 Maven 测试/打包、冒烟、启动应用、刷新看板等任务；输出显示在 Output 窗口。
- **`.slnx` 解决方案（文件管理视图）**：`DiDian.slnx` 仅用于在 Solution Explorer 中按逻辑分组浏览/编辑文档、Java 源码、资源、脚本、看板与 .github 模板；**不执行 MSBuild 构建**（没有 .NET 工程），构建/测试仍走 `tasks.vs.json` 或终端脚本。
- **Java 断点调试**：如需真断点调试 Java，请使用 VS Code（Java 扩展）或 IntelliJ IDEA；VS 2026 中通过任务运行 Maven 与 `java -jar` 获取完整日志。

> 说明：VS 2026 的 `tasks.vs.json` 与 `launch.vs.json` 机制参考 Microsoft Learn：[Create build and debug tasks for "Open Folder" development](https://learn.microsoft.com/en-us/visualstudio/ide/customize-build-and-debug-tasks-in-visual-studio?view=visualstudio)、[Solution (.slnx) file](https://learn.microsoft.com/en-us/visualstudio/extensibility/internals/solution-dot-slnx-file?view=visualstudio)。

## 2 接入文件清单

| 文件 | 作用 |
| --- | --- |
| `DiDian.slnx` | Visual Studio 2026 解决方案文件（XML 新格式）；逻辑文件夹按“前后端分离 + 后端模块/分层”归档：`/文档/{需求与设计,测试,实施与过程,记录,归档,界面与导出,模板}/`、`/看板/`、`/后端/{user,task,station,billing,notify}/{Controller,Service,Mapper,Entity,DTO-VO,Test}/`、`/后端/{common,config,启动入口,测试基线,资源,构建}/`、`/前端/{入口与构建,路由,状态管理,接口,视图,组件,样式,静态资源,文档与截图}/`、`/测试与QA/`、`/脚本与工具/`、`/协作/`、`/工程配置/`；由 `code/scripts/update-vs-slnx.mjs` 生成 |
| `tasks.vs.json` | Open Folder 任务定义（根目录入库，VS 2026 优先读取）；列出 Maven/冒烟/运行/看板/MySQL 等任务 |
| `.editorconfig` | 统一编码/缩进/换行；`*.ps1` 强制 UTF-8 BOM（PS 5.1 中文安全） |
| `.gitignore` | 新增 `.vs/`、`*.suo`、`*.user` 忽略（本地 VS 状态不入库） |
| `code/scripts/run-app.ps1` | 供 VS 任务调用：按 h2/mysql profile 打包启动应用（输出在 VS Output 窗口） |
| `code/scripts/open-vs2026.ps1` | 一键用 VS 2026 打开本项目（默认 Open Folder；`-Solution` 打开 `DiDian.slnx`；`-DryRun` 只打印命令） |
| `code/scripts/update-vs-slnx.mjs` | 新增/删除文件后刷新 `DiDian.slnx`（自动按业务模块与文档分类归档，跳过图片/导出二进制/构建产物） |

### 2.1 逻辑文件夹：前后端分离与后端模块/分层（2026-12-25 优化）

`slnx` 不移动仓库中的实际文件，只调整 Solution Explorer 的逻辑分组；2026-12-25 在模块归档基础上进一步拆为 **后端 / 前端**，后端按“业务模块 → 技术分层”展开，前端按“入口/路由/状态/接口/视图/组件/样式”展开。业务模块分组与 `code/src/main/java/com/didian/<module>`、`code/src/test/java/com/didian/<module>` 对应；测试类按所在模块归入 `Test`，根级测试（`ApiContractTest`、`EnvSmokeTest`）归入 `/后端/测试基线/`；资源统一归 `/后端/资源/`。前端目录 `code/frontend/` 当前在 `main` 不存在（#54 尚未合入），合入后生成器会自动按前端分层生成文件夹；`/测试与QA/` 对应 `qa/**`。

| 逻辑文件夹 | 内容 |
| --- | --- |
| `/文档/需求与设计/` | 01、02、03、04、08、09 |
| `/文档/测试/` | 05 |
| `/文档/实施与过程/` | 06、07、10–16、README、CHANGELOG、STATUS、issues.csv、角色故事 |
| `/文档/记录/` | records（评审、核对、汇报记录） |
| `/文档/归档/` | archive |
| `/文档/界面与导出/` | ui、export（HTML 可编辑件） |
| `/文档/模板/` | templates |
| `/看板/` | docs/dashboard |
| `/后端/<module>/Controller/` | 接口入口类（`*Controller.java`；user/task/station/billing/notify） |
| `/后端/<module>/Service/` | 业务服务类（`*Service.java`） |
| `/后端/<module>/Mapper/` | 数据访问接口（`*Mapper.java`） |
| `/后端/<module>/Entity/` | 领域实体类（如 User/TaskOrder/Parcel/Settlement/Message） |
| `/后端/<module>/DTO-VO/` | 入参与出参类（`*DTO.java` / `*VO.java`） |
| `/后端/<module>/Test/` | 对应模块测试（如 task 的 DispatchServiceTest、billing 的 WorkdayServiceTest） |
| `/后端/common/`、`/后端/config/` | 公共能力与配置（统一响应/异常/JWT/拦截器/定时入口等） |
| `/后端/启动入口/` | `DidianApplication` |
| `/后端/测试基线/` | 根级测试类（ApiContractTest、EnvSmokeTest 等） |
| `/后端/资源/` | main/test resources |
| `/后端/构建/` | `code/pom.xml`、`code/README.md` |
| `/前端/入口与构建/` | `index.html`、`src/main.js`、`App.vue`、`package*.json`、Vite 配置等（合入后生成） |
| `/前端/路由/`、`/前端/状态管理/`、`/前端/接口/`、`/前端/视图/`、`/前端/组件/`、`/前端/样式/`、`/前端/静态资源/`、`/前端/文档与截图/` | Vue 前端对应目录（合入后生成） |
| `/测试与QA/` | `qa/**` 测试覆盖映射与 QA 回报（当前 main 为空） |
| `/脚本与工具/` | `code/scripts`、dashboard 模板 |
| `/协作/` | `.github` 模板与 workflows |
| `/工程配置/` | 根 README、项目骨架、`tasks.vs.json`、`.editorconfig`、`.gitignore`、`.gitattributes` |

## 3 打开方式

### 3.1 一键脚本（推荐）

```powershell
# 打开项目文件夹（Open Folder，任务菜单可用）
powershell -NoProfile -ExecutionPolicy Bypass -File code/scripts/open-vs2026.ps1

# 打开 DiDian.slnx 解决方案（文件管理/浏览视图）
powershell -NoProfile -ExecutionPolicy Bypass -File code/scripts/open-vs2026.ps1 -Solution

# 仅检查定位到的 devenv.exe 与目标路径
powershell -NoProfile -ExecutionPolicy Bypass -File code/scripts/open-vs2026.ps1 -DryRun
```

脚本通过 `vswhere.exe` 查找 `Visual Studio * 2026` 实例（本机为 `Visual Studio Community 2026` / `E:\VS2026` / `18.9.2`），失败时回退 `E:\VS2026` 等常见路径。

### 3.2 手动打开

- **Open Folder**：VS 2026 菜单 `File → Open → Folder…` → 选择 `E:\软件工程\SFT_project`；
- **解决方案**：`File → Open → Project/Solution…` → 选择 `DiDian.slnx`；
- 打开后在 **Solution Explorer** 右键任意文件/文件夹即可看到 `DiDian: …` 任务（Build 类型的任务也会出现在 Build 菜单/右键 Build 区域）；Output 窗口查看执行输出。

### 3.3 刷新解决方案文件

新增/删除源码或文档后：

```powershell
node code/scripts/update-vs-slnx.mjs
```

再重新打开 `DiDian.slnx`（或 VS 提示重新加载）。`DiDian.slnx` 只列文本/工程文件；`docs/图片`、`docs/export` 的二进制由资源管理器/Git 管理，不放入解决方案视图。

## 4 tasks.vs.json 任务一览

| 任务名 | 等价命令（终端） | 类型/用途 |
| --- | --- | --- |
| `DiDian: check-env（环境自查）` | `code/scripts/check-env.ps1` | 环境 6 项自查 |
| `DiDian: mvn test（H2，提交前必过）` | `code/scripts/mvn.ps1 test` | Build 任务；基线 12 tests / 0 failures |
| `DiDian: mvn package（构建 jar）` | `code/scripts/mvn.ps1 package` | Rebuild 任务；产物 `code/target/didian-0.1.0.jar` |
| `DiDian: smoke（H2 冒烟 6 项）` | `code/scripts/smoke.ps1 -Profile h2` | 启动/验证/自动停止，约 30 秒 |
| `DiDian: run app（H2，免 MySQL）` | `code/scripts/run-app.ps1 -Profile h2` | 前台启动应用（`http://127.0.0.1:8080`） |
| `DiDian: run app（MySQL，需先启动 MySQL）` | `code/scripts/run-app.ps1 -Profile mysql` | 需先运行 `mysql-start` / 初始化 |
| `DiDian: dashboard refresh（刷新协作看板）` | `code/scripts/dashboard.ps1` | 拉 GitHub 实时状态生成 `docs/dashboard/index.html`（自动取 GitHub Desktop 凭据 / `GITHUB_TOKEN`） |
| `DiDian: dashboard offline（离线重建看板 HTML）` | `code/scripts/dashboard.ps1 -Offline` | 用上次快照重建 HTML |
| `DiDian: open dashboard（打开看板页面）` | 打开 `docs/dashboard/index.html` | 浏览器查看 |
| `DiDian: mysql start（启动本机 MySQL）` | `code/scripts/mysql-start.ps1` | 本机 MySQL 8.4.9（无服务，进程启动） |
| `DiDian: mysql stop（停止本机 MySQL）` | `code/scripts/mysql-stop.ps1` | 停止 MySQL |
| `DiDian: mysql init -Reset（重置库与种子，破坏性）` | `code/scripts/mysql-init.ps1 -Reset` | **会删库重建**，慎用 |
| `DiDian: smoke（MySQL，需先重置种子）` | `code/scripts/smoke.ps1 -Profile mysql -NoBuild` | 需先 `mysql-init -Reset` |

> 任务说明：所有 PowerShell 任务均以 `powershell.exe -NoProfile -ExecutionPolicy Bypass -File …` 调用；路径由 `${workspaceRoot}` 宏解析，项目路径含中文也不受影响。若右键菜单未显示任务：确认以 **Open Folder** 方式打开（非 `.slnx` 解决方案），并在 Solution Explorer 右键根目录/任意文件选择 `Configure Tasks` 或重新加载项目。

## 5 推荐 VS 2026 使用方式

1. **打开项目**：`code/scripts/open-vs2026.ps1`（Open Folder）或手动 `File → Open → Folder`；
2. **日常开发**：
   - 文档/规范：编辑 `docs/*.md`，提交前跑 `mvn test` 任务（12/12）；
   - Java：编辑 `code/src/main/java/com/didian/**`，修改后跑 `mvn test` / `mvn package`；需要启动时跑 `run app（H2）`；
   - 看板：改完 Issue 状态（GitHub 标签 `状态：推进中/待评审/已收尾` 或 `blocked`）后跑 `dashboard refresh`，在浏览器打开 `docs/dashboard/index.html`；
   - MySQL 联调：`mysql start` → `mysql init -Reset`（仅在需要重置时）→ `run app（MySQL）`；
3. **Git**：VS 2026 原生 Git 集成直接使用仓库根 `E:\软件工程\SFT_project`；分支/PR 规范仍按 `README §7`、`06 §8`、`15`；
4. **文件编码**：`.editorconfig` 统一 UTF-8（LF）；`.ps1` 使用 UTF-8 BOM；不要用 VS 的“另存为 ANSI/GBK”破坏中文；
5. **不放入解决方案的目录**：`code/target/`（构建产物）、`.vs/`（本地状态）、`docs/图片` 与 `docs/export` 的二进制（按 Git 管理）；如需加入可编辑 `update-vs-slnx.mjs` 的过滤规则。

## 6 验证记录（2026-12-20）

- `vswhere -all -products * -format json`：检出 **Visual Studio Community 2026 18.9.2**（`E:\VS2026`）与 VS 2022 17.14（`E:\VS-2022`）；本接入只针对 2026；
- `open-vs2026.ps1 -DryRun`：定位 `E:\VS2026\Common7\IDE\devenv.exe` 与 `E:\软件工程\SFT_project`/`DiDian.slnx` 成功（不自动抢已有 VS 窗口，需时手动打开）；
- `tasks.vs.json`：JSON 语法校验通过（13 个任务，version 0.2.1）；
- `DiDian.slnx`：XML 解析通过，文件清单由 `update-vs-slnx.mjs` 生成（当前文件数见脚本输出）；
- `.gitignore`：`.vs/`、`*.suo`、`*.user` 已忽略；`tasks.vs.json` 位于根目录并纳入 Git；
- 项目原有 `mvn.ps1 test` 仍 12/12 `BUILD SUCCESS`（本接入不修改 Java/构建逻辑）。

## 7 已知限制与回退

- VS 2026 无原生 Java/Maven 构建与调试；本接入不承诺 VS 内 Java 断点调试；`tasks.vs.json` 提供外部命令式构建/运行/测试；
- `.slnx` 是文件管理视图，不含可构建 project；请用 Open Folder 执行任务；
- 若 VS 2026 版本对 `tasks.vs.json` 的菜单显示有差异，可在 VS 中右键根目录 → `Configure Tasks` 让 VS 重写/合并任务定义（保留 `version`/`tasks` 字段即可）；
- 回退：删除 `DiDian.slnx`、`tasks.vs.json`、`.editorconfig`、`code/scripts/run-app.ps1`、`code/scripts/open-vs2026.ps1`、`code/scripts/update-vs-slnx.mjs`；还原 `.gitignore` 与 README/STATUS/CHANGELOG 中本接入条目即可（不影响项目源码与构建）。

## 8 变更记录

| 日期 | 变更 | 备注 |
| --- | --- | --- |
| 2026-12-20 | 首版：VS 2026 Open Folder 任务、`DiDian.slnx`、`.editorconfig`、启动/打开/刷新脚本 | CN-034 |
| 2026-12-25 | 解决方案逻辑文件夹按业务模块归档；随后进一步拆分为后端模块/分层与前端分层（仅 `.slnx` 分组与生成器规则，不改业务代码） | — |
