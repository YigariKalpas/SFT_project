# 项目状态（快照）

> 快照时间：2026-12-25 · 阶段：**实施开始**（I-07/I-08 冻结收口完成；**I-00 环境与复核完成**，**接口骨架已搭建**；本机 `main` 仍为骨架 + A 端基础改动，C 的 5 个 PR 分支未合并，业务实现与前端待补）
> 本文随提交入库，用于说明「当前在哪个阶段、剩什么、谁要补什么」。

## 1 所处阶段

| SDLC 阶段 | 状态 | 交付物 |
| --- | --- | --- |
| 需求获取与分析 | ✅ 完成 | 01、02 |
| 需求规格说明 | ✅ **已冻结（v2.0）** | `01-需求规约.md`、`archive/v2.0-需求规约-冻结/` |
| 概要设计 | ✅ 完成（§2.6 与 `schema.sql` 对齐；§2.3 示例与 08 对齐） | 03 |
| 详细设计 | ✅ 完成（4.1–4.4 类设计 + §5 实现细节） | 04 |
| 测试规约 | ✅ 完成（43 条 TC，未落 JUnit） | 05 |
| 实施计划与远端 | ✅ 完成（4 人 A/B/C/D；48 条 Issue 已按 W1–W4 调整并同步 GitHub；**DDL 2027-01-08**） | 06、07、`08`、`issues.csv` |
| 环境与骨架 | ✅ I-00 完成 + 第二轮复核：H2/MySQL 8 + 脚本 + 28 组接口骨架；当前 **17 tests**（CN-041 新增 ConfigValidatorTest 5 项） | `code/`、`scripts/` |
| 界面设计 | ✅ 完成：09 规约 + 可点击原型 + 21 张截图 + docx/pdf 导出 | `09`、`docs/ui/`、`docs/图片/ui/`、`docs/export/` |
| 进度分析 | ✅ 完成：10 骨架进度与课程结构分析（2026-12-15 基线） | `10` |
| 启动与口径冻结 | ✅ I-06（#41）、I-07/I-08（#42/#43）均已关闭；B/C 2026-12-20、D 2026-12-25 确认，A 按 CN-042 收口冻结（最新 DDL 2026-12-20 18:00）；I-05/I-63/I-65/I-67 → P0；I-63~I-67 待 W2–W3 落地；飞书简稿见 11 | `06` §2.5/§2.6、`12`、`11`、`records/2026-12-25-口径冻结收口记录.md` |
| 编码与单测 | 🟡 本机 `main` 骨架 + A 端基础改动（75 个主 Java 文件、5 个测试类、main 实测 17/17）；C 的 5 个 PR 分支已 fetch 未合并；Service 业务实现/前端工程待补 | 代码、`records/2026-12-23-提交梳理与本机代码现状.md` |
| 集成/系统测试 | ⬜ 未开始 | 05 的 43 TC 未落地 |
| 部署与演示 | ⬜ 未开始 | — |

## 2 进度

| 交付物 | 完成度 | 关键缺口 |
| --- | --- | --- |
| 01 需求规约 | 100%（冻结 v2.0） | 评审人/日期栏空；调研数据为模拟值 |
| 02 需求分析规约 | 100% | — |
| 03 概要设计规约 | 100% | §2.4 原型已补（引用 09 与 21 张截图） |
| 04 详细设计规约 | 100% | 4.2/4.3 SQL 与 4.1 编号仍可去重 |
| 05 测试规约 | 100% | 43 条 TC 尚未全部落成自动化测试 |
| 06 实施计划 | 100% | 团队姓名/评审日期待填 |
| 07 I-00 环境归档 | 100% | 第二轮复核见 §3.6（12 tests / 冒烟 6 项 PASS） |
| 08 接口约束规约 | 100% | 28 组接口状态已标注（✅可运行 / 🟡占位），占位清单见 §12 |
| 09 界面设计规约 | 100% | 界面设计（21 页）与导出件完成；Vue 3 + Element Plus 工程实现待 I-14 起 |
| 10 骨架进度与课程结构分析 | 100% | 基线 2026-12-15：后端骨架 ≈90%、整体 ≈75–80%；W3 为容量峰值；Ch12+ 课件未下发，理论依据待补 |
| 12 过程管理与质量控制 | 100% | 模板/Gate/SQA/度量/基线/风险已定义（M4–M8 Gate）；I-63~I-67 待 W2–W3 落地 |
| 13 启动待办清单 | 100% | 2026-12-18 快照：W1 剩余 8 条（9.5 人日，含 I-07/I-08 冻结确认）+ W2–W3 过程控制 5 条（3.5 人日）+ M4 Gate 检查清单 + 分人任务；随状态在每周五复盘更新 |
| 14 四人职责分工表 | 100% | A/B/C/D 职责、目录/接口/表/分支/Issue 归属与决策边界；含微信复制版（§1）与表格版（§2–§4） |
| 15 PR 提交与 Issue 反馈规范 | 100% | PR P1–P10 / 评审 R1–R8 / Issue 反馈 F1–F8、阻塞/完成/缺陷/提问最小要素、模板与检查单；`.github/` PR/Issue 模板同步（CN-028） |
| 代码 | 约 35% | 本机 main 骨架 + A 端基础改动；登录/JWT 业务、派发真实算法、仓配/任务业务、前端工程未开始（C 的分支实现未合并） |
| 导出件 | 界面设计已导出（docx/pdf） | `递点-界面设计.docx` / `.pdf` 已生成；`递点-规约合集.docx` 仍为 12-09 版（编辑脚本未入库，最终归档时重生成） |

## 3 冻结规则

`01-需求规约.md` v2.0 已冻结：后续 02/03/04/05 与代码以本版为准；改需求须 CN 单 + 影响分析 + 评审，不在 01 直接改。工程口径变更已登记为 `CHANGELOG.md` CN-013（H2）、CN-014（本机环境）、CN-015（远端工程化）、CN-016（复核与接口骨架）。

## 4 环境与接口基线

- 本机：Temurin JDK 24（`JAVA_HOME` 已固化）、Maven 3.9.15、**MySQL 8.4.9**（`root/root`，库 `didian`，无 Windows 服务需 `scripts/mysql-start.ps1` 启动）、Node 24、Git 2.52；用户 `PATH` 已前置 MySQL/Maven/JDK 的 bin；
- 运行：`scripts/check-env.ps1`（环境）、`scripts/mvn.ps1 test`（**17 条测试**，可在任意目录执行）、`scripts/smoke.ps1`（H2 冒烟 6 项）、`scripts/smoke.ps1 -Profile mysql`（MySQL 冒烟）、`scripts/mysql-init.ps1 [-Reset]`（建库 + 双种子）；
- 数据库：开发自查可用 H2（`h2` profile，内存库 + `data-h2.sql`）或本机 MySQL 8（默认 profile，`schema.sql` + `data-mysql.sql`）；两模式冒烟均 PASS；
- 接口：**以 `docs/08-接口约束规约.md` 为准**（统一响应/错误码/HTTP 映射、校验枚举、鉴权、幂等并发、28 组接口状态、变更流程）；
- 账号口径：6 个种子账号（admin / station1 / station2 / student1 / student2 / rider1），初始口令 `Dd#123456`；`password_hash` 已为 bcrypt 哈希（CN-031）；注册/登录/JWT 已实现（CN-049，`didian.auth.enabled=true`，注册/登录/匿名试算放行）；
- ID 口径：`rider_id` 统一指 `rider_profile.id`（种子中 `rider1` = `rider_profile.id=1`、`user.id=6`）；
- 远端（GitHub）：`main`/`develop` + 8 条 `feature/<area>` 分区分支；`main` 与 `develop` 均需 PR + 1 review（禁直推/禁强推/禁删；owner 仅应急绕过），并叠加 repository ruleset「main/develop 分支保护（PR 评审 + 禁强推/删）」（CN-027）；`feature/*` 由 ruleset 禁删/禁非快进；18 标签（新增 `prio:critical`）、5 里程碑、**48 条 Issue**（**14 关闭 / 34 open**；#1、#2、#3、#4、#6、#7、#27、#41、#42、#43、#44、#45、#46、#48 已关闭；**48/48 已 assign**：A=YigariKalpas 19、B=Rayrayrayray35 12、C=Booooyy 9、D=zzih1205 8）；规则与编号对照见 `docs/06` §8、`README` §7；
- **计划（CN-018/CN-022）**：团队 4 人 **A/B/C/D**（A 23.5 / B 20 / C 16 / D 18.5 人日，合计 78.0；48 条 Issue）；周期 **W1–W4（2026-12-15 → 2027-01-08）**；里程碑 M4 W1、M5 W2–W3 初、M6 W3、M7 W4 前半、M8 01-07~01-08；裁剪清单见 `06` §5.3；
- **启动与口径冻结（CN-020，2026-12-18）**：I-06~I-08 启动/口径冻结（A，W1）；四人分工界限见 `06` §2.5；**统一基本口径冻结 DDL：2026-12-18 24:00**（B/C/D 20:00 前确认；CN-026 提前；CN-027 将 I-07/I-08 重新打开待冻结）；飞书简稿见 `11`；
- **回退强制分配与文档强化（CN-022，2026-12-18）**：**不强制 assign**（已清除全部 assignee；Issue 以主责代号 A/B/C/D 标注，成员认领后自行 assign 自己）；新增 I-63~I-67 文档校验与过程管理控制任务（A，W2–W3，3.5 d）；管理控制机制与模板见 `12-过程管理与质量控制.md`；
- **账号发派与 DDL/口径冻结（CN-026，2026-12-18）**：分组 A=YigariKalpas、B=Rayrayrayray35、C=Booooyy、D=zzih1205；36 条已 assign（B 12 条待邀请接受）；启动模块 DDL 细化：I-02 2026-12-18、I-01/I-03/I-05/I-20 2026-12-19、I-10 2026-12-20、I-63/I-64/I-66/I-67 2026-12-23、I-65 2026-12-29；**统一基本口径冻结 DDL：2026-12-18 24:00 生效**（20:00 前 #42/#43 确认；#41 汇总 @ 到个人）；
- **启动项关闭与优先级（CN-023，2026-12-18）**：I-06/I-07/I-08 状态 open → closed（完成评论；口径 12-18 提前冻结生效）；新增 `prio:critical` 标签并标注三条；I-05/I-63/I-65/I-67 由 P1 → P0；当时 Issue 48 条（4 关闭/44 open），剩余 75.0 人日，W1 剩余 8.0，容量余量 -3.0（裁剪后保底 ≈66.0）；后经 CN-027 更正，见下。
- **分支规则与 Issue 状态（CN-027，2026-12-18）**：`main`/`develop` 新增 repository ruleset「main/develop 分支保护（PR 评审 + 禁强推/删）」（id 29889398：deletion、non_fast_forward、pull_request 1 approval / dismiss stale / thread resolution；RepositoryRole admin bypass_mode=always）；I-07(#42)/I-08(#43) 由 closed → open（待今晚 24:00 冻结后关闭）；I-06(#41) 保持 closed；现为 **2 closed / 46 open**，剩余 **76.5 人日**（A 22.0 / B 20 / C 16 / D 18.5），W1 9.5，容量余量 -4.5（裁剪后保底 ≈67.5）。

- **启动反馈盘点与再次提醒（CN-029，2026-12-19）**：C @Booooyy 已在 #43（4 项必须修改 + 1 项建议）、#7（4 项协助请求 + 本地 17 测试通过/真实 bcrypt 待接入）、#27（I-40 计价 3 问）反馈；B @Rayrayrayray35 当时无反馈（协作者邀请仍 pending，12 条 Issue 未 assign）；D @zzih1205 当时无反馈；已在 #41/#42/#43/#12/#11/#33 再次 @。
- **全员反馈与冻结决议（CN-030，2026-12-20）**：B/C/D 均已反馈（C 4+1、D 12 项、B 7 项 + #42 接口确认）；B 已接受邀请，48/48 已 assign；A 发布 `docs/records/口径冻结决议-2026-12-20.md`（拟 12-20 18:00 冻结生效，含 F-01..F-19 裁决与回写清单）；快速回写 01/02/03/04/05/09 若干 MUST 项。
- **W1 起步（CN-031，2026-12-20）**：`code/pom.xml` 增加 `spring-security-crypto`；H2/MySQL 种子 6 账号 `password_hash` 替换为 `Dd#123456` 的 bcrypt 哈希（每账号独立 salt）；`mvn.ps1 test` 12/12 通过；现有库需重置/同步种子（见 CN-031）。
- **A 端框架与协作看板（CN-032，2026-12-20）**：common 框架新增 `ErrorCode.LOGIN_LOCKED=1003`（HTTP 429）与 `BizException/Result` data 载荷；schema/schema-h2 增加 `task_order.parcel_id` + `uk_task_parcel`，种子 task_order 补 parcel_id；`TaskMapper.weightOfDay/countOfDay` 改 `parcel_id` + `delivered_at`；新增 `code/scripts/dashboard.mjs` / `dashboard.ps1` / `code/dashboard/template.html` 与生成物 `docs/dashboard/index.html` + `data.json`（48 Issue 实时看板、筛选、里程碑/成员负载、状态列）；`mvn.ps1 test` 12/12 通过。
- **冻结前最终核对（CN-033，2026-12-20）**：按 Issue 四人讨论裁决（CN-030）优先于文档冲突，核对 28 组接口 / UC / 文档；报告 `docs/records/口径冻结前最终核对-2026-12-20.md`；回写 01/02/03/04/05/08/09 剩余 MUST 项（单件裁剪、取消仅 PENDING、无挂起/撤回、取件码角色/人工字段、有效日 delivered_at、角色边界、UI 顺延等）；`RegisterDTO.role` 仅 STUDENT 与 `PickupDTO` 人工字段同步；`mvn.ps1 test` 12/12 通过；冻结待 18:00 确认。
- **Visual Studio 2026 接入（CN-034，2026-12-20）**：本机 VS Community 2026 18.9.2（`E:\VS2026`）接入；新增 `DiDian.slnx`（143 文件、7 个逻辑文件夹）、`tasks.vs.json`（13 项 Open Folder 任务）、`.editorconfig`、`.gitignore` 忽略 `.vs/`、`code/scripts/run-app.ps1`/`open-vs2026.ps1`/`update-vs-slnx.mjs` 与 `docs/16-Visual Studio 2026 接入说明.md`；采用 Open Folder + 外部 PowerShell/Maven（VS 无原生 Java 调试）；JSON/XML/PS 语法与 `open-vs2026.ps1 -DryRun` 校验通过；`mvn.ps1 test` 仍 12/12。
- **反馈跟进与 A 审核清单（CN-035，2026-12-22）**：冻结 #42/#43 B、C 已确认（D 未确认）；C 已提交 5 个 open PR（#49 I-40、#50 I-10、#51 I-41、#52 I-42、#53 I-11），其中 #49/#50 非 draft、#51/#52/#53 为 draft，均无 review；报告 `docs/records/2026-12-22-反馈跟进与A审核清单.md` 列明 A 审核/决策项（冻结收口、#49 匿名试算权限、#50 后完成 #3 开鉴权、#53 审计/锁序、#51/#52 调度与 MySQL 验证、#6 CI、D 推进）与新增约束；看板刷新为 48 Issue（2 closed / 46 open），`DiDian.slnx` 更新为 144 文件。
- **提交梳理与本机代码现状（CN-036，2026-12-23）**：核对本机 `main` @ `426e2fa` 工作区干净、74 Java 文件、`mvn.ps1 test` 实测 12/12；梳理 CN-029–CN-035 的 main 提交及 C 的 5 个 `origin/feat/*` 分支提交（#49–#53）但均未合入 main、未在本机复跑；报告 `docs/records/2026-12-23-提交梳理与本机代码现状.md`，并在 CN-035 报告追加本机实况补充。
- **相关 Issue 考察与 A 审核材料（CN-037，2026-12-23）**：对 I-10/I-11/I-40/I-41/I-42（#7/#8/#27/#28/#29）与 PR #49–#53 做代码/口径考察；临时 worktree 复跑 H2 测试：#50 I-10 33 项 1 Error（Java 24 下 Mockito/ByteBuddy 不支持），#49 30/30、#51 32/32、#52 35/35、#53 40/40 通过；报告 `docs/records/2026-12-23-相关Issue考察与A审核材料.md` 列明关键代码、缺口与 A 待裁决 P0/P1 清单（口令 72 字节、匿名试算、#53 Token/审计、调度/名单、零有效日、审计 operator 等）；未改代码、未合 PR、未关 Issue。
- **概要设计图表优化（CN-038，2026-12-23）**：`docs/03` 架构图细分为 2.1.1 总体分层、2.1.2 模块依赖与跨模块接口、2.1.3 部署与外部接口视图，补图中元素/节点说明；2.2.1–2.2.5 补 user/task/station/billing/notify+common 设计类图与元素说明；保留用户对 `03`（修订历史、参考条目、关键取舍标题）与 `04`（修订日期）的未提交修改；未改变任何接口、字段、状态、表或约束口径。
- **CI/CD 基础流水线（CN-039，2026-12-24）**：新增 `.github/workflows/ci-cd.yml`，推送/PR 自动执行 JDK 17 Maven test（H2）并上传 Surefire 报告；`main` 推送构建并上传 jar artifact；`v*` tag 发布 GitHub Release；支持手动触发；首次运行 `main @ 9316ce0` 成功（run #1：CI success / CD package success / tag release skipped）。
- **解决方案前后端分层归档（CN-040，2026-12-25）**：`DiDian.slnx` 逻辑文件夹拆为后端（user/task/station/billing/notify 按 Controller/Service/Mapper/Entity/DTO-VO/Test 分层；common/config/启动入口/测试基线/资源/构建）与前端（入口/路由/状态/接口/视图/组件/样式/静态资源/文档与截图，合入前端后生成）；生成器与 docs/16 同步；未改业务代码/接口约束/口径/架构；最终回测 `mvn test` 12/12、H2 冒烟 PASS，无需回退。
- **A 端任务推进（CN-041，2026-12-25）**：新增 `ConfigValidator` 对 `didian.*` 业务参数做启动期 fail-fast 校验及 5 项测试（`mvn.ps1 test` 17/17）；main/develop 规则集增加 `CI · Maven test (H2)` required status check；本机 MySQL 8.4 启动并 `mysql-init.ps1 -Reset`（14 表/6 账号/2 驿站/5 包裹/5 档价）+ `smoke.ps1 -Profile mysql -NoBuild` PASS；未改接口路径/字段/错误码/表结构/冻结口径。
- **口径冻结收口（CN-042，2026-12-25）**：B/C 2026-12-20、D 2026-12-25 确认冻结；#42 标签 `状态：待评审` → `状态：已收尾`，#42/#43 均 closed（completed）；发布 `docs/records/2026-12-25-口径冻结收口记录.md`；Issue 状态更新为 7 closed / 41 open；D 12-24 旧口径措辞清单作为非阻断文档清洁项转入 I-63~I-67；未改接口、字段、错误码、表结构或冻结口径。
- **完整 CI/CD 质量产线（CN-043，2026-12-25）**：`.github/workflows/ci-cd.yml` 拆分为格式与结构、内容与接口契约、前端接口快照/构建、Maven H2 测试、构建产物、tag Release 作业；新增 `code/scripts/ci/` 校验脚本与 PowerShell 包装、`docs/api/frontend-api-snapshot.json`（28 组/44 归一化契约路由/41 后端路由）；构建产物含 Surefire、前端 dist tgz、jar + sha256，并在 tag 发布；main/develop 规则集登记 4 个 CI required context。
- **用户/测试口径澄清（CN-044，2026-12-27）**：确认口令 6–64 Unicode 字符且 UTF-8 ≤72 字节（超出 1101）；接口 (24) 通过 `RIDER` / 驳回 `STUDENT`；成功登录同事务写 `status_flow`（`biz_type=USER`、`biz_id/operator=userId`、`to_status=LOGIN_SUCCESS`，失败返回 5000 不签发 Token）；RIDER→STUDENT 在途检查维持；TC-B-07 按 CN-030 F-14 顺延，本期有效 TC 42 条；PR #50 P0 修复 `bc5b19c` 复跑 33/33 通过，C 第 3–5 项待推送。
- **文档校验补齐与旧计价措辞清洁（CN-045，2026-12-27）**：`check-docs.mjs` 增加必需词/旧词黑名单上下文校验、I-xx `docs/06 §4` 与 `issues.csv` 双源一致性、旧追溯标记禁止；`docs/01` 第 98 行、`docs/02` 第 507 行旧计价措辞改为五档固定价/计价规则；I-63（#44）补齐验收，CI 内容作业复验通过。
- **过程度量脚本（CN-046，2026-12-28）**：新增 `metrics.mjs`/`metrics.ps1`，统计 Issue 状态/按人分布、TODO(I-xx)、Surefire 测试数、TC 覆盖、周工作量与文档校验状态；`--write` 回填本文件 §7 度量快照（48 Issue、9 closed/39 open、TODO 26、测试 17、有效 TC 42/完整 0/部分 4/未覆盖 38/延期 1）。
- **W2 评审/缺陷实例（CN-047，2026-12-28）**：新增 `REV-2026-12-27-01-PR55-I14前端评审.md` 与 `DEF-台账-2026-12-27.md`；DEF-001（PR #55 真实模式资料字段不一致，待 D 修复）、DEF-002（PR #50 Clock mock，已由 `bc5b19c` 修复）；I-64（#45）实例归档完成。
- **UI-13/UI-19 真实模式范围（CN-048，2026-12-28）**：按推荐保持 28 组接口冻结；UI-13/UI-19 真实模式只展示/执行现有接口，缺省数据以 Mock 演示并显式标注，不把空列表伪装为成功；P0 资料字段仍待 D 修复，P1 不再要求新增接口。
- **开启鉴权与匿名试算（CN-049，2026-12-29）**：#50 合入 `main` 并开启 `didian.auth.enabled=true`；注册/登录与匿名试算放行，其余 `/api/**` 需 Token；用户模块改 Token 身份；`ApiContractTest` 增加登录 Token、smoke 用 station/rider/student Token 并修复 `-Port`；本机 51/51 测试与 H2 冒烟 PASS。
- **答辩历史版本归档（CN-050，2026-12-29）**：新增 F1 冻结快照 `docs/archive/2026-12-20-口径冻结基线/`（来源 `b26113d`，01–12 共 12 份只读副本）与答辩索引 `docs/records/2026-12-29-历史版本与变更说明（答辩）.md`（B0→B1→B2→F1→W2、CN-042–CN-051 前后对照、历史查看命令）；不改变基线编号与当前文档。
- **I-40 定价修复合入 main（CN-051，2026-12-31）**：PR #49 合并 feature/billing（`c5ea638`）并合入 main（`9958fc9`）；`PricingRuleMapper` 左闭右开、`BillingService` 五档白名单/非法配置 1101、`BillingServiceTest` 18 项；main 测试 **69/69**、H2 冒烟 PASS；#27 已关闭。
- **I-12 审核口径确认（CN-052，2026-12-31）**：审核通过 C 在 #9 提出的口径：驳回理由缺失/纯空白返回 `1101` 且保持 `PENDING`；驳回后 30 天冷却期内重申返回 `2002`，从驳回时刻恰好满 30 天可重申；并发申请返回原申请 ID、并发审核仅一次成功且仅写一条角色流水；回写 02/03/04/05/08 与审核记录 `docs/records/2026-12-31-A审核-I-12-驳回理由与冷却期.md`；C 代码仍在本地，待推送 PR 后复跑测试，Issue #9 保持 open。
- **I-42/I-41 月结与批量核定口径（CN-053，2027-01-01）**：自动月结按当前 ACTIVE 骑手、0 有效日生成 0 元单（与 #29/docs/08 §7(28) 查询补生成一致）；明细不一致按阻断确认 + 2002 + 告警日志、不改状态；审计 operator 统一 `userId`；4001 无 HTTP 入口仅服务层预留；I-41 系统错误分类按现实现固定；PR #52 合并 feature/billing 并经 main `e3276e4` 合入，main 测试 **141/141**。
- **I-11/I-12/I-13 评审反馈收口（CN-054，2027-01-01）**：`approved_at` 统一为审核时间（通过/驳回时刻）；`ReviewDTO.reason` 最长 255、超长 `1101`；排班校验失败统一 `1101`；地址越权审计方案落档并关闭 #8；PR #57 已补代码/测试（分支 106/106），待同步 main 与 MySQL 回归后再合并。
- **I-31/I-24 阻塞接管最小实现（CN-055，2027-01-01）**：A 接管 B 逾期的两项阻塞最小实现：PR #58 批次幂等/列表详情/定时调度/容量近似与 PR #59 人工/取件码核销+库存释放+流水；均合并 feature 后合入 main（`53b3312`/`8e72dab`），main 测试 **147/147**；边界与缺失功能已写入 #20/#16/#21/#5 与 PR，@B 审核并完善，Issue 保持 open。
- **I-32 分配算法（CN-056，2027-01-01）**：A 实现件型分组、同件型楼栋聚类、容量 M=2/L=4/F=3 上限 6、剩余容量/上次派发/今日单量公平排序与聚类优先；PR #61 合入 feature/task 后合入 main（`bf4545b`），main 测试 **150/150**；#21 待 B 复核关闭。
- **需求规约修订与用例概览图调整（CN-057，2027-01-02）**：保留用户对 `docs/01-需求规约.md` 的修改（新增 4.4 勤工助学 Mock 等）为基准；重绘 `5_0_overview_i2.png`，人物/用户（学生/骑手/站长/资助中心·运营）置最左，右侧仅外部接口（CSV到站清单/支付 Mock/勤工助学 Mock）；已通知 #42/#43/#60/#40/#38，相关口径后续同步全权由 A 负责。
- **需求规约第二轮修订与用例概览 i3（CN-058，2027-01-02）**：保留用户新增的 4.3 勤工助学 Mock、4.4 校园认证接口 mock 修订；保留 `5_0_overview_i2.png`，新增 `5_0_overview_i3.png`：右侧新增校园接口，U-03 连向勤工助学 Mock/校园接口，学生到 O-01/O-04 的两条关联合并为共用主干；01 图引用改为 i3；再次通知 #42/#43/#60/#40/#38，全权由 A 负责。
- **I-13 排班校验合入（CN-059，2027-01-02）**：PR #62（C）按 CN-054 实现 `start<end`、档案不存在/非 ACTIVE 返回 `1101` 且不落库；`RiderShiftIntegrationTest` 8 项；A 复审合并 feature/user→main，main 测试 **158/158**；#10 关闭，PR #57/#9 仍待 C 同步 main/MySQL。
- **子系统用例图按 i3 统一（CN-060，2027-01-02）**：新增 `5_1_user_auth_i2.png`、`5_2_task_order_i3.png`、`5_3_station_wms_i3.png`、`5_4_pricing_settlement_i3.png`；人物/角色置左、右侧仅外部接口、系统调度不再作为外部 actor；任务图合并学生到 O-01/O-04 的共用主干；`docs/01` §5 图引用更新，旧图保留，用户修订不覆盖。
- **去除资助中心/运营、合并 O-01/O-02 与任务图外部接口（CN-061，2027-01-02）**：重绘 `5_0_overview_i4.png`、`5_1_user_auth_i3.png`、`5_2_task_order_i4.png`、`5_4_pricing_settlement_i4.png`；删除左侧“资助中心 / 运营”；合并 O-01 发布代取任务与 O-02 订单分批派发与骑手确认为 O-01 代取任务与批次派发确认；任务订单图连接校园接口、勤工助学 Mock、CSV到站清单、支付 Mock；仅调整 `docs/01`（5.2 合并、5.4 参与者/异常流、附录 A 追踪行），docs/02–05 后续再基于 01 同步。
- **基于 01 最小同步下游文档（CN-062，2027-01-02）**：同步 02（F-0/F-4、用例/故事/外部接口）、03（2.5.4/2.5.5、架构图与元素说明）、05（账号与 UC 映射）、06/12/15 与 docs/README 的 O-02 示例引用；docs/04/08/09 无直接冲突未改；保留用户对 01 的删除修改。
- **I-12 骑手申请幂等与冷却期合入（CN-063，2027-01-02）**：PR #57（C）实现重复/并发申请返回既有、驳回后 30 天冷却期内重申 2002、驳回理由非空白校验与审核记录时间；`RiderApplicationIntegrationTest` 新增；A 审核合并 feature/user→main（`a629c22`→`f6b917a`），main 测试 **167/167**；#9 关闭。
- **billing 契约修复（CN-064，2027-01-02，已实施）**：PR #56 反馈的 `/api/rider/workdays` H2 500 改为 `between first and last` 月查询（H2/MySQL 通用，非法月份 1101）；`SettlementVO` 增加 `id` 供 `/api/settlement/{id}/confirm` 使用；同步 03/04/08 字段说明；新增 `BillingContractFixIntegrationTest` 4 项，本机 H2 测试 **171/171**；PR #63 四项必需 CI 通过并合并 main `6d725e0`。
- **需求分析规约对齐 demo 精简并优化图（CN-065，2027-01-02）**：移除 02 的章节结构、1.5 用户需求/故事、2.3.4 子系统接口视图、2.4 概念取舍与 2.3.2.1 概念模型；F-1~F-4 活动图统一自上而下并扩充节点信息；F-5 类图覆盖 11 个类，补齐常量与方法；同步 docs/README、05、10 引用；本轮仅文档更正，不做 Issue @ 同步。

## 5 待办（按优先级）

1. **I-10/I-14**：登录（bcrypt + JWT 签发）+ 开启 `AuthInterceptor`（移除过渡参数）+ 前端骨架与登录页；
2. **I-30/I-31/I-32/I-33**：任务发布、批次列表/定时派发、分配算法、确认/拒接/改派；
3. **I-21–I-25**：包裹导入、取件码、核销、滞留/退回；
4. **I-40–I-45**：档位配置维护、有效日/月结定时、B-02 复核、争议处理；
5. **I-50/I-51**：把 05 的 43 条 TC 落成 JUnit/H2 测试与并发专项；
6. 评审人/日期与团队姓名补齐（文档签字栏）。

## 6 需要外部输入

| 项 | 影响 |
| --- | --- |
| 评审人名单与评审日期 | 冻结生效、修订历史签字栏 |
| 真实调研数据 | 01 §3 目前为模拟值 |
| B-02「统计遗漏复核」是否独立用例 | 决定 01 是否需解冻一次 |
| 团队分工 / 课程规范 / 封面要素 | 定稿与提交格式、GitHub Issue 分配 |

## 7 度量快照（I-65 自动生成）

> 由 `code/scripts/metrics.mjs --write` 生成；每周五演示前更新。

<!-- METRICS:START -->
> 生成日期：2026-12-31；数据源：`docs/issues.csv`（48 条）+ `docs/dashboard/data.json` 快照。

- **Issue**：48 条；closed 14 / open 34；open 中 `blocked` 2（I-04、I-32）；状态标签：未标注 33、推进中 1。
- **按人（open/closed，剩余人日）**：A 7/12（13.0 d）；B 12/0（20.0 d）；C 7/2（12.0 d）；D 8/0（18.5 d）。
- **周工作量（open 剩余 / 计划总）**：W1 1.5 / 11.0 d（open 1）；W2 13.5 / 18.0 d（open 8）；W3 32.0 / 32.5 d（open 16）；W4 16.5 / 16.5 d（open 9）；未排期 0.0 / 0.0 d（open 0）。
- **自动化测试**：69 条（Surefire（8 个报告））。
- **TC 覆盖**：有效 42 条；完整 0、部分 4、未覆盖 38、延期 1（来源：CN-044/D 映射基线（qa CSV 未合入 main））。
- **TODO(I-xx)**：20 处；按 Issue：I-21×1、I-23×2、I-24×1、I-25×3、I-30×1、I-31×3、I-34×1、I-35×3、I-36×1、I-37×2、I-41×1、I-42×1。
- **文档校验**：check-docs=PASS；check-api-doc=PASS。
<!-- METRICS:END -->
