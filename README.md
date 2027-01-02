# 递点（DiDian）· 校园驿站协同与代取配送平台

> 软件工程课程团队项目。**Web 浏览器（学生 / 骑手 / 站长三角色共用）+ 模块化单体后端（Spring Boot 3.3.5 / JDK 17 / MyBatis / MySQL 8）+ 派发调度器**。
> 需求口径以冻结的 `docs/01-需求规约.md`（v2.0）为准；基本情况：校园驿站协同与代取配送（B 档位：代取主链路 + 驿站仓配 + 计价结算）。

## 1 项目速览（冻结口径摘要）

| 项 | 口径 |
| --- | --- |
| 客户端 | Web 浏览器（三个角色共用），后续可加小程序 |
| 架构 | 模块化单体：`user / task / station / billing` + `notify` + 调度器；无网关、无 Redis、无 MQ、无 Feign |
| 派发 | 按学生订单创建时间 + 件型，每 15 分钟窗口分批派发（站点 + 窗口唯一幂等）；楼栋聚类；容量 6 分；确认窗口 60 秒；改派 2 次后转人工调度；**无抢单** |
| 件型 | 只做 **M 中件**（≤10 kg / ≤60 cm，2 分）、**L 大件**（≤25 kg / ≤120 cm，4 分）、**F 易损件**（3 分）；普通小件入驿站自提；**只有 M 可拼单（≤2 件）**，L/F 不可拼 |
| 送达 | 宿舍楼下交接（不上楼、无楼层费） |
| 价格 | 固定五档 **3 / 5 / 6 / 8 / 10 元**（件型 × 距离 × 是否易损） |
| 骑手与审核 | 勤工助学岗位；**站长单级审核**（申请 → 通过/驳回），无复审；站长可排班与调配 |
| 计酬 | **日薪 100 元 / 有效工作日**，月上限 **15 天（1500 元）**；有效工作日 = 当日派发重量 **≥20 kg 或** 件数 **≥10**；未达标不保留无效日记录；不计时不按件计酬 |
| 取件 | 取件码 6 位 / 5 次失败 / 锁 10 分钟；滞留 3 天催取、7 天退回 |

## 2 基本环境需求

| 组件 | 版本要求 | 用途 | 必需性 | 本机现状 |
| --- | --- | --- | --- | --- |
| JDK | **17+**（`pom.xml` 的 `java.version=17`） | 编译、测试、运行 | 必需 | **Temurin 24.0.2**，`C:\Users\86156\.jdks\temurin-24.0.2`（`JAVA_HOME` 已设为用户环境变量） |
| Maven | **3.9+** | 构建、测试、打包 | 必需 | **3.9.15**，`C:\Users\86156\.maven\maven-3.9.15\bin`（已加入用户 PATH） |
| MySQL | **8.x** | 主数据库（生产口径） | 必需（生产）；本地已装 | **8.4.9**（`Oracle.MySQL`，winget 安装），`C:\Program Files\MySQL\MySQL Server 8.4\bin`（已加入用户 PATH）；库 `didian` 已建并灌种子；`root / root` |
| H2 | 2.2.224（随 Maven `runtime` 依赖） | 免装数据库的开发自查 / 单测 | 可选（`h2` profile） | 无需安装，`application-h2.yml` 已配好 |
| Node.js | **≥18** | 前端工程（待建，I-14 起） | 后续必需 | **v24.14.0** |
| Git | 可用即可 | 版本管理 / GitHub | 必需 | **2.52.0**（`E:\Git`） |
| PowerShell | Windows PowerShell 5.1+ | 运行 `scripts/*.ps1` | 必需（Windows） | Windows 11 |
| 端口 | **8080 空闲** | 后端 HTTP | 必需 | 空闲（`smoke.ps1` 会在末尾自动停应用） |
| 操作系统 | Windows 10/11 | 本仓库脚本为 PowerShell；`mvn test` 与 `java -jar` 跨平台 | — | Windows 11 amd64，zh_CN |

> 不要求 JDK/Maven/MySQL 在 PATH：`scripts/check-env.ps1`、`mvn.ps1`、`smoke.ps1` 会自动探测 `JAVA_HOME`、`%ProgramFiles%\Java`、`%ProgramFiles%\Eclipse Adoptium`、`%USERPROFILE%\.jdks`、`%USERPROFILE%\.maven\*`、`%USERPROFILE%\.m2\wrapper\dists\*`、`C:\Program Files\MySQL\MySQL Server 8.4\bin` 等常见位置。

## 3 本机环境搭建结果（已执行，一次性）

### 3.1 用户级环境变量（`setx` 等效，新开终端生效）

| 变量 | 值 | 说明 |
| --- | --- | --- |
| `JAVA_HOME` | `C:\Users\86156\.jdks\temurin-24.0.2` | Maven 与脚本均使用该 JDK |
| 用户 `PATH`（前置） | `C:\Program Files\MySQL\MySQL Server 8.4\bin`、`C:\Users\86156\.maven\maven-3.9.15\bin`、`%JAVA_HOME%\bin`（实际写入绝对路径） | 新终端可直接 `mvn` / `mysql` |

> 说明：系统级 PATH 里的 `C:\Program Files\Common Files\Oracle\Java\javapath`（Oracle java 25 垫片，只有 `java.exe`，无 `javac.exe`）会让裸 `java` 指向它；但 Maven 使用 `JAVA_HOME`，`mvn -v` 显示 `Java version: 24.0.2 ... runtime: C:\Users\86156\.jdks\temurin-24.0.2`；`check-env.ps1` / `mvn.ps1` / `smoke.ps1` 也只认带 `javac.exe` 的完整 JDK，故无影响。
> 新开终端后 `mvn -v` 与 `check-env.ps1` 均应通过；未重开终端时，可直接用 `scripts/mvn.ps1`（自动探测环境）。

### 3.2 本机 MySQL 8.4.9（无 Windows 服务，以进程启动）

| 项 | 值 |
| --- | --- |
| 安装方式 | `winget install --id Oracle.MySQL -e`（8.4.9） |
| 安装目录 | `C:\Program Files\MySQL\MySQL Server 8.4\bin` |
| 配置文件 | `C:\ProgramData\MySQL\MySQL Server 8.4\my.ini`（`basedir`、`datadir`、`port=3306`、`bind-address=127.0.0.1`、`utf8mb4`、`log-error`） |
| 数据目录 | `C:\ProgramData\MySQL\MySQL Server 8.4\Data`（`mysqld --initialize-insecure` 初始化） |
| 账号 / 库 | `root / root@127.0.0.1:3306`（与 `application.yml` 一致）；库 `didian`（utf8mb4），已执行 `schema.sql` 与 `data-mysql.sql` |
| 启停 | `code/scripts/mysql-start.ps1` / `mysql-stop.ps1`；`mysql-init.ps1 [-Reset]` 重建库与种子 |
| 自动启动 | 因未以管理员权限注册服务，**开机后需手动运行 `mysql-start.ps1`**（或以后用管理员执行 `mysqld --install` 注册服务） |

MySQL 侧实测：`tables_cnt=14`、`users=6`、`stations=2`、`parcels=5`、`rules=5`；应用以默认 MySQL profile 启动后 `batch/run` 与 `ack` 冒烟均 PASS（见 `docs/07-I-00-环境构建与自查.md` §3.5）。

### 3.3 H2 免装模式

`h2` profile 使用内存库 `jdbc:h2:mem:didian`（MySQL 兼容模式），每次启动自动执行 `schema-h2.sql` + `data-h2.sql`；测试默认也激活 `h2`（`src/test/resources/application.yml`）。**不装 MySQL 也能完成建表、种子、单测、HTTP 冒烟**。

## 4 快速开始（在 `SFT_project/` 根目录执行）

### 4.1 三条自查命令（提交前必过，I-00 DoD）

```powershell
powershell -NoProfile -ExecutionPolicy Bypass -File code/scripts/check-env.ps1
powershell -NoProfile -ExecutionPolicy Bypass -File code/scripts/mvn.ps1 test
powershell -NoProfile -ExecutionPolicy Bypass -File code/scripts/smoke.ps1
```

| 命令 | 通过标准 |
| --- | --- |
| `check-env.ps1` | 6 项全 PASS，末尾 `SELF-CHECK: PASS`（输出 `-Json` 便于脚本读取） |
| `mvn.ps1 test` | **17 tests / 0 failures / BUILD SUCCESS**（EnvSmoke 4、Workday 4、ApiContract 3、ConfigValidator 5、Dispatch 1） |
| `smoke.ps1`（默认 `-Profile h2`） | jar、端口、Tomcat、`batch/run`（`code=1`）、`ack`（`data=true`）、`billing/quote`（M/跨校区 → 5 元）、`messages`（total≥1）全 PASS，结束后自动停应用 |

### 4.2 以 MySQL 模式运行（生产口径，默认 profile）

```powershell
# 1) 确保 MySQL 在运行（未启动会连接失败）
powershell -NoProfile -ExecutionPolicy Bypass -File code/scripts/mysql-start.ps1
# 2)（可选）重置库与种子数据
powershell -NoProfile -ExecutionPolicy Bypass -File code/scripts/mysql-init.ps1 -Reset
# 3) 打包并运行（默认连接 localhost:3306/didian，root/root）
powershell -NoProfile -ExecutionPolicy Bypass -File code/scripts/mvn.ps1 package
java -jar code/target/didian-0.1.0.jar
# 4) 或直接做 MySQL 模式冒烟（自动启停）
powershell -NoProfile -ExecutionPolicy Bypass -File code/scripts/smoke.ps1 -Profile mysql -NoBuild
```

> MySQL 模式下种子里的 2 条 `PENDING` 任务在 `batch/run` 后会变为 `DISPATCHED`，`ack` 后变为 `ACCEPTED`；重复冒烟前先 `mysql-init.ps1 -Reset` 恢复初始数据。

### 4.3 以 H2 模式运行（免 MySQL，离线演示推荐）

```powershell
powershell -NoProfile -ExecutionPolicy Bypass -File code/scripts/mvn.ps1 package
$env:SPRING_PROFILES_ACTIVE = 'h2'
java -jar code/target/didian-0.1.0.jar
# 浏览器打开 http://127.0.0.1:8080/h2-console：JDBC URL jdbc:h2:mem:didian，用户 sa，密码留空
```

> 用环境变量 `SPRING_PROFILES_ACTIVE=h2`，不要用 `-Dspring-boot.run.profiles=h2`（经 `mvn.cmd` 传参在 PowerShell 5.1 下会被拆词）；`spring-boot:run` 在本机会报 `ClassNotFoundException`，统一用 `package + java -jar`。

### 4.4 脚本一览（`code/scripts/`）

| 脚本 | 作用 |
| --- | --- |
| `check-env.ps1` | 环境自查（JDK/Maven/Node/Git/数据库/8080），支持 `-Json` |
| `mvn.ps1` | 自动探测 JDK 与 Maven 后执行 `mvn`（支持 `test`/`package`/`spring-boot:run` 等） |
| `smoke.ps1` | 启动冒烟（`-Profile h2|mysql`，`-NoBuild`，`-Port`） |
| `mysql-start.ps1` | 启动本机 MySQL（隐藏窗口、等待 3306 就绪） |
| `mysql-stop.ps1` | 停止本机 MySQL（`mysqladmin shutdown`，失败时结束 `mysqld`） |
| `mysql-init.ps1` | 建库 `didian` 并执行 `schema.sql` + `data-mysql.sql`（`-Reset` 先删库重建） |
| `dashboard.ps1` | A 端协作看板：拉取 GitHub Issue 状态并生成 `docs/dashboard/index.html`（`-Offline` 用上次快照）；配套 `dashboard.mjs` + `code/dashboard/template.html` |
| `run-app.ps1` | 按 h2/mysql profile 打包并前台启动应用（供 Visual Studio 2026 任务/终端使用；日志输出到当前窗口） |
| `open-vs2026.ps1` | 一键用 Visual Studio 2026 打开本项目（默认 Open Folder；`-Solution` 打开 `DiDian.slnx`；`-DryRun` 只校验路径） |
| `update-vs-slnx.mjs` | 刷新 `DiDian.slnx` 文件清单（按目录分组，跳过图片/导出二进制/构建产物） |
| `ci/check-format.mjs`（`check-format.ps1`） | 格式与结构：行尾空白、混合换行、`*.ps1` UTF-8 BOM、JSON 可解析、XML/`.slnx` 良构 |
| `ci/check-docs.mjs`（`check-docs.ps1`） | 内容：01–12 必需章节、相对链接/图片、CN/TC 编号唯一、`issues.csv` 完整性 |
| `ci/check-api-doc.mjs`（`check-api-doc.ps1`） | 接口文档：`docs/08 §7` ↔ Controller 路由 ↔ `docs/03 §2.3` 请求路径 |
| `ci/check-frontend-api.mjs`（`check-frontend-api.ps1`） | 前端接口快照：校验 `docs/api/frontend-api-snapshot.json`，并在 `code/frontend` 存在时校验前端 HTTP 调用命中契约 |
| `metrics.mjs`（`metrics.ps1`） | I-65 过程度量：Issue 状态/按人分布、TODO(I-xx)、自动化测试、TC 覆盖、周工作量；`--write` 回填 `docs/STATUS.md` 度量段 |

> **协作看板（A 端）**：执行 `powershell -NoProfile -ExecutionPolicy Bypass -File code/scripts/dashboard.ps1` 刷新 `docs/dashboard/index.html`；协作者按 `docs/15` 维护 `状态：推进中/待评审/已收尾` 与 `blocked` 标签即可在看板自动归类。

### 4.5 Visual Studio 2026 接入（管理视图与常用任务）

本机已安装 **Visual Studio Community 2026 18.9.2**（`E:\VS2026`）。项目为 Java/Maven + Node + Markdown，VS 2026 无原生 Java/Maven 项目系统与 Java 调试器，因此采用 **Open Folder + `tasks.vs.json`** 作为开发任务入口，并以 **`DiDian.slnx`** 作为文件管理/浏览视图：

```powershell
# 推荐：Open Folder 打开（任务菜单可用）
powershell -NoProfile -ExecutionPolicy Bypass -File code/scripts/open-vs2026.ps1
# 打开 DiDian.slnx 解决方案视图
powershell -NoProfile -ExecutionPolicy Bypass -File code/scripts/open-vs2026.ps1 -Solution
```

- 根目录 **`tasks.vs.json`**（Visible in Solution Explorer / source-controlled）：`check-env`、`mvn test`、`mvn package`、`smoke (H2/MySQL)`、`run app (H2/MySQL)`、`dashboard refresh/offline/open`、`mysql start/stop/init -Reset`；
- **`DiDian.slnx`**：逻辑文件夹 `/文档/`、`/代码/Java/`、`/代码/资源与配置/`、`/脚本与工具/`、`/看板/`、`/协作/`、`/工程配置/`；新增文件后运行 `node code/scripts/update-vs-slnx.mjs` 刷新；
- **`.editorconfig`**：统一 UTF-8/LF 与缩进；`*.ps1` 使用 UTF-8 BOM；`.gitignore` 已忽略 `.vs/`、`*.suo`、`*.user`；
- 详细任务清单、限制与验证见 **`docs/16-Visual Studio 2026 接入说明.md`**。

### 4.6 CI/CD 流水线与质量门禁（CN-043）

`.github/workflows/ci-cd.yml` 将质量检查、构建与发布拆成独立作业（名称即分支保护 required status check 的 context）：

| 作业 | 内容 | 产物 |
| --- | --- | --- |
| `CI · Format & structure` | 改动行 `git diff --check` + 仓库格式/JSON/XML 校验 | — |
| `CI · Content & API contract` | 文档章节/链接/CN/TC/CSV 校验 + `docs/08 §7` ↔ Controller ↔ `docs/03 §2.3` 一致性 | — |
| `CI · Frontend snapshot & build` | 接口快照校验；`code/frontend` 存在时 `npm ci`、lint/format/test（有脚本才跑）、`npm run build` | 前端 `dist` tgz |
| `CI · Maven test (H2)` | `mvn -B -ntp test` | Surefire 报告 |
| `CI · Build artifacts` | 依赖以上 4 个作业；构建 Spring Boot jar 并生成 SHA-256 | jar + `.sha256` |
| `CD · Release artifacts (tag v*)` | `v*` 标签时下载 jar/前端/校验和并发布 GitHub Release | GitHub Release 附件 |

本地复核（任选一种；PowerShell 包装需绕过执行策略）：

```powershell
node code/scripts/ci/check-format.mjs
node code/scripts/ci/check-docs.mjs
node code/scripts/ci/check-api-doc.mjs
node code/scripts/ci/check-frontend-api.mjs
# 或：powershell -NoProfile -ExecutionPolicy Bypass -File code/scripts/check-docs.ps1
```

- 前端接口快照见 `docs/api/frontend-api-snapshot.json`；契约变更后用 `node code/scripts/ci/check-frontend-api.mjs --update` 同步快照并随 CN 提交；
- `main`/`develop` 的必需检查包含上述 4 个 `CI · ...` 作业（`package`/`release` 是构建与发布作业，不作为 PR 门禁）；
- 构建产物：每次运行上传 Surefire 报告；前端存在时上传 `didian-frontend-<sha>`；`CI · Build artifacts` 上传 `didian-jar-<sha>`（含 jar 与 `didian-jar.sha256`）；`v*` 标签发布以上全部附件。

## 5 目录结构

```text
SFT_project/
├─ README.md                      ← 本文件（环境需求、搭建、快速开始）
├─ 项目骨架.md
├─ DiDian.slnx                    ← Visual Studio 2026 解决方案视图（文件管理；CN-034）
├─ tasks.vs.json                  ← VS 2026 Open Folder 任务（mvn/smoke/run/dashboard/mysql；CN-034）
├─ .editorconfig                  ← 编码/缩进/换行约定（CN-034）
├─ docs/                          ← 课程交付文档（01–16、issues.csv、CHANGELOG、STATUS）
│  ├─ records/口径冻结决议-2026-12-20.md ← 统一基本口径冻结决议（CN-030）
│  ├─ records/口径冻结前最终核对-2026-12-20.md ← 冻结前最终核对报告（CN-033）
│  ├─ records/2026-12-22-反馈跟进与A审核清单.md ← 2026-12-22 反馈进度/A 审核/新增约束（CN-035）
│  ├─ records/2026-12-23-提交梳理与本机代码现状.md ← 提交梳理与本机代码现状（CN-036）
│  ├─ records/2026-12-23-相关Issue考察与A审核材料.md ← I-10/I-11/I-40/I-41/I-42 审核材料（CN-037）
│  ├─ records/2026-12-25-未处理提交汇总与本地运行考察.md ← 未处理提交与本地运行考察（CN-040）
│  ├─ records/2026-12-25-解决方案结构归档提交与最终回测.md ← 结构归档与最终回测/拉取要求（CN-040）
│  ├─ records/2026-12-25-口径冻结收口记录.md ← I-07/I-08 冻结收口与关单记录（CN-042）
│  ├─ records/REV-2026-12-27-01-PR55-I14前端评审.md ← W2 评审实例（I-64，CN-047）
│  ├─ records/DEF-台账-2026-12-27.md ← W2 缺陷台账实例（I-64，CN-047）
│  ├─ records/2026-12-29-历史版本与变更说明（答辩）.md ← 答辩历史版本/变更索引（CN-050）
│  ├─ archive/2026-12-20-口径冻结基线/ ← F1 冻结文档快照（来源 b26113d）
│  ├─ api/frontend-api-snapshot.json ← 前端接口契约快照（docs/08 §7 + Controller；CN-043）
│  ├─ api/README.md               ← 快照生成/校验说明（CN-043）
│  ├─ dashboard/index.html        ← A 端协作看板（+ data.json 快照；dashboard.ps1 刷新）
│  ├─ 01-需求规约.md               （v2.0 冻结）
│  ├─ 02-需求分析规约.md
│  ├─ 03-概要设计规约.md
│  ├─ 04-详细设计规约.md
│  ├─ 05-测试规约.md
│  ├─ 06-实施计划与Issue分工.md
│  ├─ 07-I-00-环境构建与自查.md    ← 环境输出与自查要求（Issue I-00 归档）
│  ├─ 08-接口约束规约.md           ← 接口形式约束 / 28 组接口状态 / 幂等与鉴权 / 变更流程
│  ├─ 09-界面设计规约.md           ← 界面设计：设计系统 / 页面设计 21 页 / 交互弹窗 / 错误态 / 原型与导出
│  ├─ 10-骨架进度与课程结构分析.md ← 进度距离分析：骨架完成度、课程章节×落点、风险与 W1 行动
│  ├─ 11-飞书启动说明简稿.md        ← 飞书群公告/口径冻结公告/分人任务清单（可直接复制）
│  ├─ 12-过程管理与质量控制.md      ← 管理控制任务：评审/Gate/SQA/度量/基线/风险/模板（I-63~I-67）
│  ├─ 13-启动待办清单.md            ← 2026-12-18 快照：W1 剩余 8 条（9.5 人日）+ W2–W3 过程控制 5 条 + M4 Gate 清单 + 分人任务
│  ├─ 14-四人职责分工表（微信复制版）.md ← A/B/C/D 职责与负责部分：微信复制版 + 表格版 + 文件归属速查 + 决策边界
│  ├─ 15-PR与Issue提交反馈规范.md ← PR P1–P10 / 评审 R1–R8 / Issue 反馈 F1–F8 / 模板与检查单（CN-028）
│  ├─ 16-Visual Studio 2026 接入说明.md ← VS 2026 Open Folder 任务/slnx/脚本与限制（CN-034）
│  ├─ ui/界面原型.html             ← 可点击原型（离线单文件，三视图切换）
│  ├─ 图片/ui/ui-01..21-*.png      ← 原型页面截图（1440×1180，21 张）
│  ├─ export/                     ← 导出件：递点-界面设计.docx / .pdf（HTML 预览按 .gitignore 不入库）
│  ├─ issues.csv                  （48 条 Issue，含 I-00、I-06~I-08、I-63~I-67）
│  ├─ CHANGELOG.md                （CN-001..CN-057）
│  └─ STATUS.md
├─ .github/PULL_REQUEST_TEMPLATE.md
├─ .github/ISSUE_TEMPLATE/{task,bug_report,progress_feedback}.yml ← Issue 表单（15 §3.1/§3.5/§3.2）
├─ .github/workflows/ci-cd.yml      ← GitHub Actions：格式/内容/前端快照/Maven test/构建产物/tag Release（CN-039/CN-043）
└─ code/
   ├─ pom.xml
   ├─ scripts/                    ← check-env / mvn / smoke / mysql-start / mysql-stop / mysql-init / dashboard / run-app / open-vs2026 / update-vs-slnx / check-format|docs|api-doc|frontend-api（Node 包装）
   ├─ scripts/ci/                 ← CI 校验实现：check-format/docs/api-doc/frontend-api.mjs + api-contract.mjs
   ├─ dashboard/template.html      ← 协作看板前端模板（无外部依赖，A 端）
   └─ src/
      ├─ main/java/com/didian/    ← common(5) / config(4) / user(22) / task(11) / station(11) / billing(16) / notify(4) / DidianApplication（共 74 个 Java 文件，含 DTO/VO）
      ├─ main/resources/          ← application.yml、application-h2.yml、schema.sql、schema-h2.sql、data-h2.sql、data-mysql.sql
      └─ test/                    ← EnvSmokeTest、WorkdayServiceTest、DispatchServiceTest、ApiContractTest、resources/application.yml
```

**骨架现状（I-00 第二轮）**：28 组接口（03 §2.3 (1)–(28)）均已建路由与 DTO/VO；`common` 含统一异常处理/错误码、`config` 含 JWT 签发校验与鉴权拦截器（默认关闭）/定时任务入口；五档试算、今日进度、有效日列表、月结查询/确认、入库/上架、资料/地址簿、站内信、排班与骑手审核可运行；其余方法以 `TODO(I-xx)` 占位（返回 `code=5000`）。逐项状态与约束见 `docs/08-接口约束规约.md` §7/§12。

> **2026-12-23 本机核对**：`main` @ `426e2fa` 工作区干净，`mvn.ps1 test` **12/12** 通过；C 的 5 个 `feat/I-*` 分支已 fetch 为远程跟踪引用但**未合入 main**，本机仍未实现真实注册登录（`AuthService` 为 `TODO(I-10)`）。详见 `docs/records/2026-12-23-提交梳理与本机代码现状.md`（CN-036）。

## 6 种子账号与数据（详见 `docs/07-I-00-环境构建与自查.md` §6）

| 账号 | 角色 | 所属 | 说明 |
| --- | --- | --- | --- |
| `admin` | ADMIN | — | 系统管理员 |
| `station1` / `station2` | STATION | 站点 1 / 2 | 东区 / 南区站长 |
| `student1` / `student2` | STUDENT | — | 各 1 条 `PENDING` 任务 |
| `rider1` | RIDER | 站点 1 | `user.id=6`、`rider_profile.id=1`（ACTIVE），今日 08:00–20:00 排班 |

- 初始口令统一 `Dd#123456`；`password_hash` 已为 **bcrypt 哈希**（CN-031，每账号独立 salt）；登录/JWT 已接入（CN-049，`didian.auth.enabled=true`，注册/登录/匿名试算放行）；已有 MySQL 库需 `mysql-init.ps1 -Reset` 或按种子执行 update 同步哈希；
- **ID 约定**：`rider_id` 在 `shift / task_order / workday / settlement` 中一律指 **`rider_profile.id`**；
- 数据量：2 驿站、6 账号、5 槽位、5 件包裹（M/L/F）、5 档价、2 条待派任务、1 条站内信。

## 7 协作与远端工程化（分支、推送规则、分区与 Issue）

仓库：<https://github.com/YigariKalpas/SFT_project>（默认分支 `main`；规则详见 `docs/06-实施计划与Issue分工.md` §8）。

### 7.1 分支模型（按模块分区）

> CI/CD：推送/PR 自动运行 GitHub Actions `.github/workflows/ci-cd.yml`（CN-039/CN-043）——格式与结构、内容与接口契约、前端接口快照（有前端时构建）、JDK 17 + H2 测试、jar/前端构建产物；`v*` 标签发布 GitHub Release。作业、本地命令与产物见 §4.6。

| 分支 | 用途 | 规则 |
| --- | --- | --- |
| `main` | 发布/里程碑（M4–M8） | **受保护**：必须 PR + 1 个 approving review + 解决对话；禁止强推、禁止删除；叠加 repository ruleset「main/develop 分支保护（PR 评审 + 禁强推/删）」 |
| `develop` | 日常集成 | **受保护**：禁止直接 push，必须 PR + 1 个 approving review；过期 review 失效 + 需解决对话；禁止强推、禁止删除；叠加 repository ruleset「main/develop 分支保护（PR 评审 + 禁强推/删）」 |
| `main` / `develop`（叠加规则） | Repository ruleset「main/develop 分支保护（PR 评审 + 禁强推/删）」 | deletion、non_fast_forward、pull_request（1 approval / dismiss stale / thread resolution）；RepositoryRole admin 可紧急绕过（bypass_mode=always）；active |
| `feature/infra` `feature/user` `feature/station` `feature/task` `feature/billing` `feature/front` `feature/qa` `feature/docs` | 8 个模块分区的长期分支（与 `area:*` 标签对应） | ruleset：禁止删除/非快进 push；可作为任务分支基线与 area 集成入口 |
| `feat/I-xx-<slug>` / `fix/I-xx-<slug>` / `docs/I-xx-<slug>` / `test/I-xx-<slug>` | 任务分支（一 Issue 一分支） | 从所属 `feature/<area>` 切出 → PR 合回 → 合并后自动删除 |

流程：`feature/<area>` → `feat/I-xx-…` → PR 合入 `feature/<area>` 或 `develop` → 里程碑时 `develop` → PR → `main`（`main`/`develop` **均禁止直接 push**，需 1 个 review；已叠加 repository ruleset（CN-027）；`feature/*` 可推但禁强推/删除）。
提交信息：`<type>(<area>): <动作> (I-xx)`，例：`feat(task): 批次派发幂等 (I-31)`。
PR 模板：`.github/PULL_REQUEST_TEMPLATE.md`（P1–P10 最小要素）；PR 评审与 Issue 反馈最小要素见 `docs/15`（缺项退回；Issue 表单在 `.github/ISSUE_TEMPLATE/`）。

### 7.2 标签、里程碑与 Issue

- 标签（18 个）：`area:*`×8（infra/user/station/task/billing/front/qa/docs）、`type:*`×5（feat/test/docs/chore/bug）、`prio:*`×4（**`prio:critical`（P0 之上）**、P0/P1/P2）、`blocked`；
- 里程碑（5 个）：M4 骨架可运行、M5 主链路贯通、M6 计酬与仓配完成、M7 测试通过、M8 验收交付；
- **工程化 Issue 48 条已发布**（40 条初始 I-00..#1 … I-62..#40 + 3 条启动 I-06..#41 / I-07..#42 / I-08..#43 + 5 条文档/过程控制 I-63..#44 … I-67..#48）；**截至 2026-12-31 共 14 条已关闭（#1、#2、#3、#4、#6、#7、#27、#41、#42、#43、#44、#45、#46、#48），其余 34 条 open**（#42/#43 按 CN-042 冻结收口；#44 I-63、#45 I-64、#46 I-65、#48 I-67 已关单；#3 I-02、#7 I-10 于 CN-049 集成后关单；#27 I-40 于 2026-12-31 集成后关单）；**启动/口径 3 条保留 `prio:critical`（新增标签，P0 之上），I-05/I-63/I-65/I-67 提升为 P0**；**账号映射**：A=YigariKalpas、B=Rayrayrayray35、C=Booooyy、D=zzih1205；**48/48 已 assign**（A 19/B 12/C 9/D 8；B 于 2026-12-19 接受邀请后补 assign）；启动模块 DDL 细化与统一基本口径冻结（CN-030，DDL 2026-12-20 18:00）见 #42/#43 评论与 `docs/13`；编号 ↔ `#` 对照表见 `docs/06` §8.5；
- **2026-12-15 调整**：团队 4 人代号 **A/B/C/D**（原 6 角色合并）、截止 **W1–W4（DDL 2027-01-08）**，已同步到 40 条 Issue 正文与 5 个里程碑描述（详见 `docs/06` §2/§5、CN-018）。

## 8 文档索引

| 文档 | 说明 |
| --- | --- |
| `docs/01-需求规约.md` | 需求规格，**v2.0 冻结**（后续以它为准；改需求须 CN 单 + 影响分析 + 评审） |
| `docs/02-需求分析规约.md` | 14 用例、11 概念/分析类、4 状态图 + 4 时序图、I-01~I-10 |
| `docs/03-概要设计规约.md` | 模块化单体、28 接口、ER 与 14 张表、错误码；§2.6 已与 `schema.sql` 对齐 |
| `docs/04-详细设计规约.md` | 类设计 + §5 实现细节（Mapper SQL、DTO/VO、定时任务与事务、配置、Controller 映射） |
| `docs/05-测试规约.md` | GB/T 8567 骨架、43 条 TC、并发幂等汇总、追踪矩阵 |
| `docs/06-实施计划与Issue分工.md` | **4 人（A/B/C/D）分工界限（§2.5，账号已发派）、口径冻结时间（§2.6：统一基本口径冻结 DDL 2026-12-18 24:00；20:00 前确认）**、48 条 Issue、里程碑 M4–M8、**DDL W1–W4（2026-12-15 → 2027-01-08）** |
| `docs/07-I-00-环境构建与自查.md` | **I-00 归档**：环境基线、实测输出、产物清单、启动与自查命令、**自查要求 DoD**、已知限制 |
| `docs/08-接口约束规约.md` | **接口约束**：统一响应/错误码/HTTP 映射、校验与枚举、鉴权、28 组接口状态与文件对照、幂等与并发、变更流程 |
| `docs/09-界面设计规约.md` | **界面设计**：设计系统/组件对照、导航与路由、21 页页面设计（含原型截图）、交互弹窗、错误码映射、响应式与可访问性、原型与导出 |
| `docs/10-骨架进度与课程结构分析.md` | **进度距离分析**：骨架完成度（≈90% 后端 / ≈75–80% 整体）、距 M4（8 个 W1 Issue）与距 M8（46 Issue / 76.5 人日）、课程章节×落点、五框架活动证据链、风险与 W1 行动 |
| `docs/11-飞书启动说明简稿.md` | **飞书启动说明**：群公告版、口径冻结公告版、分人任务清单版、规则速答；I-06~I-08 启动/口径冻结 Issue 配套 |
| `docs/12-过程管理与质量控制.md` | **管理控制任务**：9 类伞活动机制（评审/Gate/SQA/配置/变更/度量/风险/沟通/文档校验）、M4–M8 Gate、REV/DEF/SQA/周报/风险模板、配置基线、度量指标；配套 I-63~I-67 |
| `docs/13-启动待办清单.md` | **当前启动待办（2026-12-18 快照）**：W1 剩余 8 条（9.5 人日，12-20 M4 Gate 前）/ W2–W3 过程控制 5 条（3.5 人日）/ 已完成 2 条 closed（I-00、I-06；I-07/I-08 重新打开待冻结）/ M4 Gate 检查清单 / 分人任务 / 认领规则 |
| `docs/14-四人职责分工表（微信复制版）.md` | **四人职责划分**：A/B/C/D 负责模块、目录、接口编号、数据表、分支、Issue（48 条明细）、不碰/评审、决策边界；§1 微信直接复制版（纯文本） |
| `docs/15-PR与Issue提交反馈规范.md` | **PR/Issue 反馈规范**：PR 提交 P1–P10、PR 评审 R1–R8、Issue 新建 I1–I7 / 进展 F1–F8 / 阻塞 / 完成 / 缺陷 B1–B7 / 提问、模板、合格示例与检查单；配套 `.github/` 模板（CN-028） |
| `docs/16-Visual Studio 2026 接入说明.md` | **VS 2026 接入**：Open Folder + `tasks.vs.json`（13 项任务）、`DiDian.slnx` 管理视图、`.editorconfig`、`run-app.ps1`/`open-vs2026.ps1`/`update-vs-slnx.mjs`、Java 调试限制与验证（CN-034） |
| `docs/ui/界面原型.html` | 可点击界面原型（学生/骑手/站长三视图；hash 路由 `#/login`、`#/s-home`、`#/r-dispatch`、`#/st-inbound` 等） |
| `docs/export/递点-界面设计.docx` / `.pdf` | 界面设计规约导出件（含 21 张原型截图；可用 Word / PDF 阅读器打开，HTML 预览可 Ctrl+P 另存） |
| `docs/issues.csv` | 48 条 Issue 的 CSV（主责 A/B/C/D、截止 W1–W4；含 I-06~I-08 启动/口径项与 I-63~I-67 文档/过程控制项；账号映射 A=YigariKalpas / B=Rayrayrayray35 / C=Booooyy / D=zzih1205，已发派；截止 W1–W4 或具体日期） |
| `docs/dashboard/index.html` | **A 端协作看板**：Issue 看板（待开始/推进中/待评审/阻塞/已完成）、筛选、里程碑/成员负载、逾期与冻结口径入口；数据由 `code/scripts/dashboard.ps1` 从 `issues.csv` + GitHub 生成（CN-032） |
| `docs/CHANGELOG.md` / `docs/STATUS.md` | 变更台账（CN 单，CN-001..CN-057）/ 阶段快照（含 I-65 自动生成的度量段） |
| `docs/api/README.md` / `docs/api/frontend-api-snapshot.json` | **前端接口快照**：`docs/08 §7` 契约 + Controller 路由快照；校验前端 HTTP 调用是否命中（CN-043） |
| `docs/records/口径冻结决议-2026-12-20.md` | 统一基本口径冻结决议（全员反馈汇总 + A 裁决；CN-030，拟 2026-12-20 18:00 生效） |
| `docs/records/口径冻结前最终核对-2026-12-20.md` | **冻结前最终核对报告**：28 组接口、UC 设计、文档回写与冲突清零结果；采用“Issue 四人设计裁决优先于既有文档冲突”的核对口径（CN-033） |
| `docs/records/2026-12-22-反馈跟进与A审核清单.md` | **2026-12-22 反馈跟进**：冻结确认（B/C 已确认、D 未确认）、C 的 5 个 PR（#49–#53）进度、A 审核/决策清单、新约束与合并顺序（CN-035；2026-12-23 追加本机实况补充） |
| `docs/records/2026-12-23-提交梳理与本机代码现状.md` | **2026-12-23 提交梳理**：本机 main 提交（CN-029–CN-035）、74 Java 文件/12 tests 实况、C 的 5 个远程分支提交与代码要点、临时 worktree 复跑结果（CN-036 及补充） |
| `docs/records/2026-12-23-相关Issue考察与A审核材料.md` | **I-10/I-11/I-40/I-41/I-42 考察材料**：Issue #7/#8/#27/#28/#29 与 PR #49–#53 的验收口径、关键代码、缺口与 A 待裁决清单（CN-037） |
| `docs/records/2026-12-25-未处理提交汇总与本地运行考察.md` | **未处理提交汇总**：开放 PR #49–#54、本机 D 前端构建/CDP 实测、分支基线与审查关注点（CN-040） |
| `docs/records/2026-12-25-解决方案结构归档提交与最终回测.md` | **结构归档与最终回测**：前后端分层归档范围、接口/口径/架构不变性核对、12/12 测试与 H2 冒烟、个人拉取要求（CN-040） |
| `docs/records/2026-12-25-口径冻结收口记录.md` | **口径冻结收口**：I-07/I-08 四方确认记录、最新 DDL、#42/#43 关单与遗留文档清洁项（CN-042） |
| `docs/records/REV-2026-12-27-01-PR55-I14前端评审.md` | **W2 评审实例**：PR #55 前端评审的 R1–R8、P0/P1/P2 发现与整改要求（I-64，CN-047） |
| `docs/records/DEF-台账-2026-12-27.md` | **W2 缺陷台账**：DEF-001（待修复）/DEF-002（已修复）及复验证据（I-64，CN-047） |
| `docs/records/2026-12-29-历史版本与变更说明（答辩）.md` | **答辩历史版本说明**：B0→B1→B2→F1→W2 当前演进、CN-042–CN-050 变更前后对照、历史版本查看命令（CN-050） |
| `docs/records/2026-12-31-A审核-I-12-驳回理由与冷却期.md` | **I-12 口径审核记录**：Issue #9 三项口径（驳回理由 1101、冷却期 2002、恰好满 30 天可重申）的 A 审核结论、文档同步与合入门槛（CN-052） |
| `docs/archive/2026-12-20-口径冻结基线/` | **F1 冻结快照**：从 `b26113d` 导出的 01–12 只读副本，用于答辩对比（CN-050） |

## 9 环境自查要求（摘要；完整表见 `docs/07-I-00-环境构建与自查.md` §7）

1. `check-env.ps1` 6 项全 PASS（JDK≥17、Maven、Node≥18、Git、数据库、8080 空闲）；
2. `mvn test` 全部通过（当前 **17 tests / 0 failures**，含 `ApiContractTest`：校验 1101、TODO 5000、五档试算；`ConfigValidatorTest` 5 项）；
3. H2 启动后 `information_schema` 中 `public` 下 14 张表、≥5 个唯一约束、种子数量正确（`EnvSmokeTest`）；
4. `smoke.ps1` 全 PASS（H2 默认；MySQL 用 `-Profile mysql`；含 `quote`/`messages` 两项接口检查），冒烟后 8080 自动释放；
5. 改 `schema.sql` 必须同步 `schema-h2.sql`，并同步 `data-mysql.sql` / `data-h2.sql`；`mvn test` 通过视为一致；
6. 改接口必须同步 `03 §2.3`、`04 §5.2/§5.5`、`08-接口约束规约.md`、`05` 追踪矩阵，并更新 `docs/CHANGELOG.md`（CN 单）；
7. 环境/口径变化写入 `docs/07` 与 `docs/CHANGELOG.md`（CN 单）。

## 10 已知限制（详见 07 §8）

- 骨架已建：28 组接口路由 + DTO/VO + 统一异常 + 鉴权拦截器（`didian.auth.enabled=true`，CN-049 已开启）+ 定时入口；**占位方法**统一抛 `5000 TODO(I-xx)`（清单见 08 §12）；
- 登录/JWT 已实现（注册/登录/失败锁定/登录流水；CN-049）、前端未开始；任务/仓配/计酬/消息等模块的 `userId/riderId` 过渡参数随各自 Issue 清理；派发算法仍为骨架简化版（容量按单数近似 6 分，未做件型拼单/楼栋聚类/排序键）；
- 骨架过渡参数：`userId`/`riderId` 暂由 query/body 传入（鉴权接入后移除，见 08 §6/§7）；
- `spring-boot:run` 在本机报 `ClassNotFoundException`，统一用 `package + java -jar`（`smoke.ps1` 走此路径）；
- 本机 MySQL 非服务模式，重启后需 `mysql-start.ps1`；MySQL 中冒烟会推进任务状态，重复前先 `mysql-init.ps1 -Reset`；
- `data-h2.sql` 为 H2 语法（`merge ... key(id)`）、`data-mysql.sql` 为 MySQL 语法（`insert ignore`），两份种子数据需保持同步。
