# 06 实施计划、Issue 分工与 DDL（截止）规划

> 依据：`01-需求规约.md`（v2.0 冻结）、`02-需求分析规约.md`、`03-概要设计规约.md`、`04-详细设计规约.md`、`05-测试规约.md`
> 现状：01–09 文档完成；代码骨架 74 个 Java 文件（I-00 第二轮已补全 28 组接口路由 + DTO/VO + 统一异常 + 鉴权拦截器 + 定时入口，Service 实现以 `TODO(I-xx)` 占位）；**I-00 环境构建已完成**（H2 + MySQL 8 + 自查脚本，12 tests / 冒烟 6 项 PASS）；**团队 4 人（A/B/C/D），DDL 2027-01-08（W1–W4）**
> 用途：把剩余开发工作拆成可领取的 Issue，明确**谁做、依赖谁、哪天交、验收看哪条 TC**

## 0 口径说明

- 本文的 **DDL = Deadline（截止时间）**，见 §5；**最终 DDL = 2027-01-08（周五）24:00**；
- **数据 DDL**（建表语句）已在 `code/src/main/resources/schema.sql`，属于 §5 W1 的任务，不在本文重复；
- 时间以 **W1–W4** 周为单位，起止 **2026-12-15 → 2027-01-08**（周内日期见 §5）；
- 团队按 **4 人**设计（代号 **A / B / C / D**，原 6 个角色合并为 4 个责任人，见 §2.1）。

---

## 1 骨架内容：已有 vs 待补

### 1.1 已有骨架（`SFT_project/code/`，74 个 Java 文件 + I-00 环境文件）

| 层 | 已有 |
| --- | --- |
| 工程 | `pom.xml`（Spring Boot 3.3 / JDK 17 / MyBatis / MySQL / H2 / validation）、`application.yml`（含 `mybatis.map-underscore-to-camel-case`、`didian.auth.*`、`didian.schedule.*`、`overdue.*`）、`application-h2.yml`、`schema.sql`（14 张表 + 唯一约束）、`schema-h2.sql`、`data-h2.sql`、`data-mysql.sql`、根 `README.md` |
| 环境自查（I-00） | `scripts/check-env.ps1`、`scripts/mvn.ps1`（任意目录可执行，自动切到 `code/`）、`scripts/smoke.ps1`（`-Profile h2|mysql`，6 项检查）、`scripts/mysql-start.ps1`、`mysql-stop.ps1`、`mysql-init.ps1`；`EnvSmokeTest`（4 条）、`ApiContractTest`（3 条）；测试 `src/test/resources/application.yml`（默认 `h2` profile） |
| 主应用 | `DidianApplication`（`@EnableScheduling`、`@MapperScan`） |
| common | `Result<T>`、`BizException`、`PageResult<T>`、`ErrorCode`（15 个错误码）、`GlobalExceptionHandler`（400/401/403/429/500 映射） |
| config | `JwtUtil`（HS256 签发/校验）、`AuthInterceptor`（`didian.auth.enabled` 开关，默认关）、`WebConfig`、`ScheduleTasks`（4 个定时入口，仅打印 TODO） |
| user | 实体 `User/Address/RiderProfile/Shift`；Mapper `UserMapper/AddressMapper/RiderMapper`；Service `AuthService`（占位）/`RiderService`；Controller `AuthController`、`UserController`（资料/地址簿，可运行）、`AdminUserController`、`RiderController`；DTO/VO `RegisterDTO/LoginDTO/LoginVO/ProfileDTO/AddressDTO/ApplyDTO/ReviewDTO/ShiftDTO/RoleDTO` |
| task | 实体 `TaskOrder/Batch`；`TaskMapper`、`DispatchService`（轮询版，批次幂等 + 条件更新确认）；`TaskService`（占位）、`TaskController`（(6)–(12) 路由 + 兼容 `/api/task/batch/run`）、`BatchController`（(13)(14)）；DTO/VO `TaskPublishDTO/TaskActionDTO/TaskVO/BatchRunDTO` |
| station | 实体 `Parcel/Slot/Station`；Mapper `ParcelMapper/SlotMapper/StationMapper`；`ParcelService`（入库/上架可运行；导入/取件码/核销/滞留占位）、`ParcelController`（(15)–(19)）；DTO `ParcelInboundDTO/ShelfDTO/PickupDTO` |
| billing | 实体 `PricingRule/Workday/Settlement`；Mapper `PricingRuleMapper/WorkdayMapper/SettlementMapper`；Service `BillingService`（五档试算，可运行）、`WorkdayService`（有效日判定）、`SettlementService`（月度补助计算/查询/确认）；`BillingController`（(20)(21)(26)(27)(28)）；DTO/VO `QuoteDTO/QuoteVO/TodayVO/WorkdayVO/WorkdayMonthVO/SettlementVO` |
| notify | `Message`、`MessageMapper`、`MessageService`、`MessageController`（(22)，可运行） |
| 测试 | `WorkdayServiceTest`（4 条）、`EnvSmokeTest`（4 条）、`ApiContractTest`（3 条：1101 校验 / 5000 占位 / 五档试算）、`DispatchServiceTest`（占位 1 条） |

### 1.2 待补实现与前端（按模块，I-00 第二轮后）

> I-00 第二轮（CN-016）已把 28 组接口的路由、DTO/VO、统一异常、鉴权拦截器（默认关闭）与定时入口搭好，占位方法统一抛 `5000 TODO(I-xx)`；逐项状态见 `08-接口约束规约.md` §7/§12。

| 模块 | 仍缺（按 Issue） |
| --- | --- |
| user | 注册/登录（bcrypt + JWT 签发，I-10）、角色同步与 `status_flow` 审计（I-02/I-10）、`AuthInterceptor` 开启与过渡参数移除 |
| task | 发布/确认/拒接/出发/送达/确认/取消/改派业务实现（I-30/I-33/I-34/I-35/I-36）、分配算法（件型分组 + 楼栋聚类 + 排序键，I-32）、批次列表/详情与定时派发（I-31）、状态流水 |
| station | CSV 导入与错误清单（I-21）、库位推荐与上架完善（I-22）、取件码随机+哈希+限流（I-23）、核销与库位释放（I-24）、滞留扫描/退回定时（I-25） |
| billing | 档位配置维护与试算完善（I-40）、23:59 有效日定时（I-41）、次月 1 日补助定时（I-42）、B-02 统计遗漏复核（I-43）、争议处理（I-45） |
| notify | 通知端口与业务事件接入（派发、改派、催取、超时）；站内信读写已可运行 |
| 前端 | Vue 3 + Element Plus 工程与页面（登录、任务、派发清单、今日进度、本月有效日、骑手管理、有效日、批次、入库、取件、结算） |
| 测试 | 05 的 43 条 TC 真正落地（I-50）、并发幂等专项（I-51）、非功能抽测（I-52） |
| 运维 | CI（`mvn test` + 冒烟，I-05）、一键演示脚本（I-54）、部署说明（I-61） |

> 骨架已写实的 6 处核心逻辑（批次幂等、条件更新派发/确认、拒小件、库位唯一占用、有效日判定、日薪封顶）在后续 Issue 中只做**补全与测试**，不重写。

---

## 2 团队分工（4 人：A / B / C / D）

### 2.1 角色与 Issue 归属（4 人）

> 课程实际 **4 人**；原 6 角（PM/RE/ARCH/DEV1/DEV2/QA）**合并**为 4 个责任人代号 **A / B / C / D**（Issue「主责」列与 `issues.csv` 的 `assignee` 列均用代号，GitHub 上再 assign 到对应姓名）。

| 代号 | 角色（合并） | 负责模块 | Issue（条数 / 人日） | 主要职责 | 评审责任 |
| --- | --- | --- | --- | --- | --- |
| **A** | 组长：PM + RE + ARCH | 工程/基建、分配算法、集成测试、文档交付 | 11 条 / **18 d** | 计划/看板/风险、需求与设计文档、I-00~I-05 基础设施、I-32 算法评审与实现、I-50 TC 集成测试、I-60~I-62 文档与导出 | 组织评审、里程碑把关、PR 批准 |
| **B** | 后端-驿站与任务（原 DEV1） | station / task | 12 条 / **20 d** | 入库/导入/上架/取件码/核销/滞留；发布/批次/确认拒接/改派/状态流转 | 并发与幂等 review（A 复核） |
| **C** | 后端-用户与计酬（原 DEV2） | user / billing / notify | 9 条 / **16 d** | 注册登录 bcrypt+JWT、资料地址、申请审核排班；五档试算、有效日、月结、B-02、争议 | 权限与金额 review（A 复核） |
| **D** | 前端与测试质量（QA + front） | 前端页面、05 测试 | 8 条 / **18.5 d** | 四组页面（登录/学生/骑手/站长）、并发/非功能抽测、回归、验收演示脚本 | 测试评审、缺陷跟踪 |

**主责唯一**；A 为全组 backup（评审、合入、收尾）；B/C 互为后端 backup（交叉 review）；D 的前端问题由对应后端 owner 支持（字段/接口以 `08-接口约束规约.md` 为准，页面以 `09-界面设计规约.md` 为准）。

### 2.2 协作节奏（W1–W4，2026-12-15 → 2027-01-08）

| 节奏 | 时间 | 产出 |
| --- | --- | --- |
| Issue 领取 | 每周一（W1 为 12-15 周二启动） | 认领当周 due 的 Issue，看板状态 → 进行中 |
| 每日站会 | 每天 10 min（线上） | 阻塞项当天同步；看板更新 |
| PR / 合并 | 每 2–3 天 | PR 关联 Issue + 验证方式；`scripts/mvn.ps1 test` 全绿 + 冒烟 PASS；`main` 合入需 1 人 review（A 批准） |
| 评审 | W2 中、W3 中 | 设计评审（接口/表/算法）+ 代码走查（交叉模块） |
| 演示 | 每周五 | 可运行增量：W1 登录+入库、W2 派发主链、W3 计酬/仓配、W4 全链路彩排 |

### 2.3 代号 → Issue 速查

- **A**：I-00、I-01、I-02、I-03、I-04、I-05、I-32、I-50、I-60、I-61、I-62
- **B**：I-20、I-21、I-22、I-23、I-24、I-25、I-30、I-31、I-33、I-34、I-35、I-36
- **C**：I-10、I-11、I-12、I-13、I-40、I-41、I-42、I-43、I-45
- **D**：I-14、I-26、I-37、I-44、I-51、I-52、I-53、I-54

### 2.4 人数伸缩（说明）

- 本课程按 **4 人（A/B/C/D）**设计（全量 72.5 人日，见 §4 合计与 §5.3 裁剪清单）；
- 若减到 **3 人**：优先把 D 的 I-52/I-53 并给 A、C 的 I-45 后置（§5.3），总量降到 ≈63 人日，按 W1–W4 仍可完成保底范围；
- 若加到 **6 人及以上**：按 §4 中 B（station/task）、C（user/billing）、D（front/qa）再各拆 1 人，恢复 6 个原角色。

---

## 3 Issue 设计规范

### 3.1 标题格式

`[area] 动作：对象` —— 例：`[task] 实现：批次生成与幂等`。
`area` 取值：`infra` `user` `station` `task` `billing` `front` `qa` `docs`。

### 3.2 标签（Labels）

| 标签 | 含义 |
| --- | --- |
| `area:user / station / task / billing / infra / front / qa / docs` | 模块 |
| `type:feat / test / docs / chore / bug` | 类型 |
| `prio:P0 / P1 / P2` | 优先级（P0 必须先做） |
| `blocked` | 被依赖阻塞（不在每日站会取消） |

### 3.3 里程碑（Milestone）

| 里程碑 | 周（日期） | 标志 | 退出 |
| --- | --- | --- | --- |
| M4 骨架可运行 | W1（12-15 ~ 12-20） | 环境 + 骨架可运行，登录 + 单条入库最小闭环（I-01/02/03/05/10/20 完成） | 登录 + 入库可跑通 |
| M5 主链路贯通 | W2–W3 初（12-21 ~ 12-30） | 发布→批次→确认→核销→送达 走通（I-30/31/33/21~24/35/32 完成） | 端到端演示成功 |
| M6 计酬与仓配完成 | W3（12-28 ~ 01-03） | 有效日/月结 + 仓配全量 + B-02 + 争议（I-25/34/36/41/42/43/45 完成） | 43 TC 主体通过 |
| M7 测试通过 | W4 前半（01-04 ~ 01-06） | 43 条 TC 通过率 ≥90%，无 S1/S2（I-50/51/52/53/54 完成） | 回归通过 |
| M8 验收交付 | 01-07 ~ 01-08 | 演示 10 分钟走通、文档/代码/导出冻结、答辩（I-60~I-62） | **DDL 2027-01-08 24:00** |

### 3.4 Issue 完成定义（DoD）

每条 Issue 必须满足 4 条才算关闭：

1. 代码合并到 `main`，`mvn test` 全绿；
2. 对应 TC 编号（见 §4「验收」列）已实现或已手工验证通过；
3. 涉及接口的，已与 03 §2.3 编号对齐；涉及表的，与 `schema.sql` 一致；
4. PR 描述里写了「怎么验证」（命令 / 测试类 / 页面路径）。

### 3.5 关联与引用

- 每条 Issue 在正文写：`关联用例：O-02`、`关联 TC：TC-O-04~09`、`关联章节：03 §2.3(13)(14)`；
- 依赖写 `depends on #I-xx`，未完成不得领取。

---

## 4 Issue 清单（40 条，4 人分区）

> 预估单位：人日（d）。**负责人代号 A/B/C/D 见 §2.1（4 人团队，角色合并）**；「截止」为计划完成周（W1–W4，日期见 §5）；`验收` 列对应 05 测试规约的 TC 编号。
> 依赖列为前置 Issue（未完成不得领取）；截止周由「依赖 + 每人每周容量（≈4.5 人日） + 里程碑」共同决定。

### 4.1 A · 组长（工程/架构/集成测试/文档交付）

> 基础设施、分配算法把关、TC 集成测试、文档与最终导出；**11 条 · 18 人日**

| ID | 标题 | 主责 | 依赖 | d | 截止 | 验收 |
| --- | --- | --- | --- | --- | --- | --- |
| I-00 | [infra] 基本环境构建与自查：H2/MySQL 模式、脚本与种子数据 | A | — | 1 | W1 | check-env PASS；12 条测试通过；H2 冒烟 6 项 PASS；README 环境需求已归纳（见 07 §3.6） |
| I-01 | [infra] 建库与种子数据：执行 schema.sql、准备测试数据 | A | I-00 | 1 | W1 | MySQL 8 可连库并初始化（mysql-init.ps1）；6 个账号 + 2 驿站 |
| I-02 | [infra] 统一响应与全局异常 + JWT 拦截器 | A | I-01 | 2 | W1 | Result/BizException/401/403 生效 |
| I-03 | [infra] 配置项校验：派发/有效日/日薪/取件码参数 | A | I-01 | 0.5 | W1 | 改配置不改代码即生效 |
| I-04 | [infra] 状态流水切面（status_flow）与操作日志 | A | I-02 | 1.5 | W2 | 核销/结算/审核均有流水 |
| I-05 | [infra] CI：mvn test + 构建脚本 | A | — | 1 | W1 | 每次推送自动跑测试 |
| I-32 | [task] 分配算法：件型分组合并 + 楼栋聚类 + 容量/公平排序 | A | I-31 | 3 | W3 | TC-O-04 分配正确；容量 6 分不超 |
| I-50 | [qa] 把 05 的 43 条 TC 落成 JUnit/H2 集成测试 | A | I-10..I-45 | 4 | W4 | mvn test 覆盖 43 TC |
| I-60 | [docs] CHANGELOG/STATUS 更新 + 答辩材料 | A | — | 2 | W3 | 台账与正文一致 |
| I-61 | [docs] 部署说明与 README 收口 | A | — | 1 | W3 | 新机按说明可跑 |
| I-62 | [docs] 导出 Word/PDF 与最终归档 | A | I-60,I-61 | 1 | W4 | export 为最终版 |

### 4.2 B · 后端-驿站与任务

> station（入库/上架/取件码/核销/滞留）+ task（发布/批次/确认改派/状态流转）；**12 条 · 20 人日**

| ID | 标题 | 主责 | 依赖 | d | 截止 | 验收 |
| --- | --- | --- | --- | --- | --- | --- |
| I-20 | [station] 单条入库 + 拒小件/超重校验 | B | I-01 | 1.5 | W1 | TC-W-01、TC-O-02/03 |
| I-21 | [station] CSV 批量导入与错误清单 | B | I-20 | 2 | W2 | TC-W-02~04 |
| I-22 | [station] 库位推荐与上架（事务 + 唯一占用） | B | I-20 | 2 | W3 | TC-W-05/06 |
| I-23 | [station] 取件码生成、哈希校验与失败限流 | B | I-22 | 2 | W3 | TC-W-07~09 |
| I-24 | [station] 核销取件（扫码/人工）+ 流水 | B | I-23 | 1 | W3 | TC-W-10 |
| I-25 | [station] 滞留扫描（3/7 天）与退回 | B | I-24 | 1.5 | W4 | TC-W-11/12 |
| I-30 | [task] 发布代取：可代取校验 + 五档试算 + 落库 | B | I-20,I-40 | 2 | W2 | TC-O-01~03 |
| I-31 | [task] 批次生成与幂等（站点+窗口唯一） | B | I-30 | 1.5 | W2 | TC-O-04/05 |
| I-33 | [task] 确认/拒接/超时改派 + 改派上限 2 次转人工 | B | I-32 | 2 | W3 | TC-O-06~09 |
| I-34 | [task] 站长调配：改派、停单、人工调度 | B | I-33,I-13 | 2 | W4 | 批次页可改派；写流水 |
| I-35 | [task] 出发/送达/确认 + 24h 自动确认 | B | I-24 | 1.5 | W3 | TC-O-12/13 |
| I-36 | [task] 取消（待派发免费 / 已接单需站长同意） | B | I-33 | 1 | W4 | TC-O-14/15 |

### 4.3 C · 后端-用户与计酬

> user（注册登录/资料地址/申请审核/排班）+ billing（五档试算/有效日/月结/复核/争议）；**9 条 · 16 人日**

| ID | 标题 | 主责 | 依赖 | d | 截止 | 验收 |
| --- | --- | --- | --- | --- | --- | --- |
| I-10 | [user] 注册/登录 + 密码 bcrypt + JWT 签发 | C | I-02 | 2 | W1 | TC-U-01~04 |
| I-11 | [user] 资料维护与地址簿 CRUD | C | I-10 | 1.5 | W2 | TC-U-05 |
| I-12 | [user] 勤工助学申请 + 站长审核（并发控制） | C | I-10 | 2 | W2 | TC-U-06~08 |
| I-13 | [user] 排班与可接单判定 | C | I-12 | 1.5 | W3 | 排班后可见、未审核不可接单 |
| I-40 | [billing] 五档价配置 + 试算（M/L/F × 距离 × 易损） | C | I-01 | 2 | W2 | 试算 3–10 元；无匹配报错 |
| I-41 | [billing] 当日重量/件数统计与 23:59 有效日判定 | C | I-35 | 2 | W3 | TC-B-01~03、TC-B-08 |
| I-42 | [billing] 月度补助生成（有效日 × 100，封顶 15 天） | C | I-41 | 1.5 | W3 | TC-B-04~06 |
| I-43 | [billing] B-02 统计遗漏复核（补记/改判） | C | I-42 | 2 | W3 | TC-B-07 |
| I-45 | [billing] 争议处理（DISPUTED → SETTLED） | C | I-42 | 1.5 | W3 | 争议后禁止确认 |

### 4.4 D · 前端与测试质量

> Web 前端四组页面（学生/骑手/站长/通用）+ 并发与非功能、回归、验收演示；**8 条 · 18.5 人日**

| ID | 标题 | 主责 | 依赖 | d | 截止 | 验收 |
| --- | --- | --- | --- | --- | --- | --- |
| I-14 | [front] 登录、我的、地址簿、骑手申请与审核页 | D | I-10..I-12 | 2.5 | W2 | 浏览器走通 U-01~U-03 |
| I-26 | [front] 站长入库/上架/取件/滞留页 | D | I-20..I-25 | 3 | W3 | 站长端四页可操作 |
| I-37 | [front] 学生任务页 + 骑手派发清单（倒计时/批量确认） | D | I-30,I-31,I-32,I-33 | 3 | W3 | 学生下单到骑手确认走通 |
| I-44 | [front] 骑手今日进度 / 本月有效日 / 站长有效日页 | D | I-41,I-42 | 3 | W3 | 进度条与日历可看 |
| I-51 | [qa] 并发与幂等专项（7 个并发点） | D | I-50 | 2 | W4 | 并发用例全通过 |
| I-52 | [qa] 非功能抽测（性能/安全/可靠性） | D | I-50 | 1.5 | W4 | 05 §4 指标达标 |
| I-53 | [qa] 回归与缺陷跟踪（缺陷单模板） | D | I-50 | 2 | W4 | 无 S1/S2 未关闭 |
| I-54 | [qa] 验收脚本与种子数据（一键演示） | D | I-52 | 1.5 | W4 | 10 分钟演示走通 |

**合计**：40 条 Issue，**72.5 人日**；按 4 人分摊：**A 18 / B 20 / C 16 / D 18.5 人日**。

**容量与前提**：4 人 × 4 周（W1–W4，2026-12-15 → 2027-01-08）× 每周约 4.5 有效人日 ≈ **72 人日**，与工作量基本持平、**缓冲仅约 0–2 人日**；因此① W4 为冲刺+收尾周（01-04 ~ 01-08，含周末投入，C 在 W4 仅 1.5–2 人日可支援 D）；② 预设 **P2 裁剪清单**（见 §5.3）：若进度吃紧按清单裁剪/降级，保底 ~65 人日交付；③ 跨端接口以 08 为准、页面以 09 原型为准，前后端并行开发不互相等待。

---

## 5 DDL（截止）规划：W1–W4（2026-12-15 → 2027-01-08）

> 团队 4 人（A/B/C/D）；总工作量 72.5 人日；周期 4 周；**最终 DDL 2027-01-08（周五）24:00**。
> 周定义（含周末，按课程项目每日可投入半天~全天的强度）：W1 12-15~12-20（6 天，启动周）；W2 12-21~12-27；W3 12-28~01-03（含元旦）；W4 01-04~01-08（5 天，冲刺+收尾）。

| 周 | 日期 | 里程碑 | 必须完成（按 owner） | 退出条件 |
| --- | --- | --- | --- | --- |
| W1 | 2026-12-15 ~ 12-20 | M4 骨架可运行 | A：I-00（done）/I-01/I-02/I-03/I-05；C：I-10；B：I-20 | 登录 + 入库最小闭环；脚本/CI 可用 |
| W2 | 12-21 ~ 12-27 | 主链路 A | A：I-04；B：I-21/I-30/I-31；C：I-11/I-12/I-40；D：I-14 | 试算 3–10 元；发布→批次；登录/申请页可用 |
| W3 | 12-28 ~ 01-03 | M5 贯通 + M6 基本完成 | A：I-32/I-60/I-61；B：I-22/I-23/I-24/I-33/I-35；C：I-13/I-41/I-42/I-43/I-45；D：I-26/I-37/I-44 | 发布→派发→确认→核销→送达 端到端；有效日/月结/仓配 |
| W4 | 01-04 ~ 01-08 | M7 测试通过 → M8 验收交付 | A：I-50/I-62；B：I-25/I-34/I-36；D：I-51/I-52/I-53/I-54（C 支援 I-53/I-54） | 43 TC ≥90%、无 S1/S2；演示/文档/导出冻结；**01-08 提交** |

> 周复盘：A 每周末主持 10 分钟站会复盘；未完成项滚动到下一周并触发 §5.3 裁剪判断（W3 末为最后裁剪点）。

### 5.1 关键路径

```
I-01 → I-20 → I-30 → I-31 → I-32 → I-33 → I-35 → I-41 → I-42 → I-54
（建库 → 入库 → 发布 → 批次 → 分配 → 确认 → 送达 → 有效日 → 月结 → 演示）
责任：A(01) → B(20,30,31) → A(32) → B(33,35) → C(41,42) → D(54)
```

**关键路径上的任何延迟都直接推后 01-08**——I-32（分配算法，A）与 I-41（有效日判定，C）是风险点：A 在 W2 末先评审算法细节，W3 第一天交付「无聚类最小可用版」。

### 5.2 依赖图（简化）

```
I-01 ─┬─ I-02 ─ I-10 ─ I-11~14
      ├─ I-20 ─ I-21/22 ─ I-23 ─ I-24 ─ I-25
      ├─ I-40 ─ I-30 ─ I-31 ─ I-32 ─ I-33 ─ I-34/36
      │                    └───── I-35 ─ I-41 ─ I-42 ─ I-43/45
      └─ I-05
I-50 依赖 I-10~I-45 全部完成（W3 末 → W4 集成测试）
```

### 5.3 风险缓冲与 P2 裁剪清单（4 人·4 周专用）

| 风险/约束 | 影响 | 应对 | 缓冲/裁剪 |
| --- | --- | --- | --- |
| 4 人×4 周容量 ≈ 72 人日，余量仅 0–2 人日 | 任一延期都会挤压 W4 | W4 为冲刺周（含周末），A 每日同步 burn-down | W4 5 天 |
| 分配算法（I-32，A）难 | 主链后移 | W2 末评审算法；W3 先「无聚类最小版」，聚类作为可选增强 | W3 中 |
| 有效日/月结（I-41/42，C）对账错误 | 金额口径返工 | W3 先写 20 kg/10 件边界测试（`WorkdayServiceTest` 已 4 条） | W3 内 |
| 前端页面（D）串行做不完 | 演示缺页面 | 按 09 原型（已定稿）模板化批量实现，接口按 08 契约先接 mock；后端并行 | W2–W3 |
| 进度吃紧（W3 末评估） | 无法全量交付 | **P2 裁剪清单（按顺序）**：① I-45 争议处理（1.5 d，后置为「确认流程 + 提示」）② I-43 B-02 统计遗漏复核（2 d，降为记录型需求）③ I-52 非功能抽测（1.5 d，只做安全/慢查询抽检）④ I-34 站长调配（2 d，保留改派/停单最小版）⑤ I-53 回归（2 d，改为冒烟 + 关键路径回归） | 最多省 ~9 人日，保底 ≈63.5 人日 |
| 需求变更 | 影响 01 冻结 | 走 CN 单（见 CHANGELOG），不直接改 01 | 每次变更需评审 |

---

## 6 数据 DDL（建表）说明

- 文件：`code/src/main/resources/schema.sql`，14 张表：`user`、`address`、`rider_profile`、`shift`、`station`、`slot`、`parcel`、`batch`、`task_order`、`pricing_rule`、`workday`、`settlement`、`status_flow`、`message`；
- 唯一约束：`uk_slot_parcel`、`uk_parcel_station_waybill`、`uk_batch_station_window`、`uk_workday_rider_day`、`uk_settlement_rider_month`；
- 执行时机：**W1**（I-01），此后表结构变更必须走 CN 单（并同步 03 §2.6 与 04 §4）；
- 种子数据（I-00 已落地双版本：H2 版 `code/src/main/resources/data-h2.sql` 与 MySQL 8 版 `code/src/main/resources/data-mysql.sql`，两版逐行等价）：2 驿站（东区/南区）、6 账号（admin / station1 / station2 / student1 / student2 / rider1）、1 骑手档案 + 1 条今日排班、5 槽位、5 件包裹（M/L/F）、5 档价、2 条待派任务、1 条站内信；明细见 `07-I-00-环境构建与自查.md` §6 与根 `README.md`。

---

## 7 里程碑验收（与 05 退出准则对齐）

| 里程碑 | 周 / 日期 | 验收 |
| --- | --- | --- |
| M4 | W1（12-20） | 应用启动；脚本/CI 可用；登录 + 单条入库成功 |
| M5 | W2 末 ~ W3 初（12-30） | 发布→批次→确认→核销→送达 端到端；试算 3–10 元 |
| M6 | W3 末（01-03） | 有效日（≥20 kg 或 ≥10 件）+ 月结（×100、封顶 15）+ 仓配全量；43 TC 主体通过 |
| M7 | W4 前半（01-06） | 无 S1/S2；性能/安全抽测通过；回归通过 |
| M8 | 01-07 ~ 01-08（**DDL 01-08 24:00**） | 演示 10 分钟一次走通；文档/代码/台账一致；答辩 |

---

## 8 远端仓库工程化（已落地）

> 仓库：<https://github.com/YigariKalpas/SFT_project>（默认分支 `main`）｜落地时间：2026-12-15（见 `CHANGELOG.md` CN-015）
> 落实 §3 的标签与里程碑、§4 的 Issue 清单，以及本节的**分支模型 / 推送规则**。

### 8.1 分支模型（按模块分区）

| 分支 | 类型 | 来源 | 合并方向 | 说明 |
| --- | --- | --- | --- | --- |
| `main` | 主干（发布） | — | `develop` → PR → `main` | 里程碑 M4–M8 收口与答辩版本；受保护 |
| `develop` | 集成分支 | `main` | 任务/模块 PR 合入 | 日常集成；受保护 |
| `feature/infra`、`feature/user`、`feature/station`、`feature/task`、`feature/billing`、`feature/front`、`feature/qa`、`feature/docs` | 模块分区长期分支（8 条，与 `area:*` 标签一一对应） | `develop` | PR 合入 `develop` | 各 area 的集成/评审入口；任务分支从其切出，合并后自动删除 |
| `feat/I-xx-<slug>`、`fix/I-xx-<slug>`、`docs/I-xx-<slug>`、`test/I-xx-<slug>` | 临时任务分支（一 Issue 一分支） | 所属 `feature/<area>` | PR 合回所属模块分支或 `develop` | PR 描述关联 Issue；合并后删除头分支 |

提交信息约定：`<type>(<area>): <动作> (I-xx)`，例：`feat(task): 批次派发幂等 (I-31)`、`docs(infra): 更新环境自查 (I-00)`。

### 8.2 推送与保护规则（已设置）

| 分支 | 规则 | 实现 |
| --- | --- | --- |
| `main` | 禁止直接 push，必须 PR；需 **1 个 approving review**；过期 review 自动失效；需解决对话；禁止强推、禁止删除；`enforce_admins=false`（owner 紧急可绕过，日常不得使用） | Classic branch protection |
| `develop` | 允许成员直接 push 集成；禁止强推、禁止删除；不强制 PR | Classic branch protection |
| `feature/*` | 禁止删除引用、禁止非快进 push；`enforcement=active`，包含 `refs/heads/feature/*` | Repository ruleset「feature 分区分支保护」 |

- 仓库设置：`delete_branch_on_merge=true`（PR 合并后自动删除头分支）；
- 推荐 PR 流程：`feature/<area>` 切 `feat/I-xx-…` → 开发并 `scripts/mvn.ps1 test` → PR（模板 `.github/PULL_REQUEST_TEMPLATE.md`：关联 Issue、改动、验证方式、DoD 检查）→ 合入 `feature/<area>` 或 `develop` → 里程碑时 `develop` → PR → `main`（1 人评审）。

### 8.3 标签（17 个，已创建）

- `area:*`（8）：`area:infra` `area:user` `area:station` `area:task` `area:billing` `area:front` `area:qa` `area:docs`
- `type:*`（5）：`type:feat` `type:test` `type:docs` `type:chore` `type:bug`
- `prio:*`（3）：`prio:P0` `prio:P1` `prio:P2`
- `blocked`（1）

### 8.4 里程碑（5 个，已创建）

| # | 里程碑 | 周（新） | 标志 | open/closed |
| --- | --- | --- | --- | --- |
| 1 | M4 骨架可运行 | W1（12-15 ~ 12-20） | 应用可启动，登录 + 入库最小闭环 | 6 / 1 |
| 2 | M5 主链路贯通 | W2–W3 初（12-21 ~ 12-30） | 发布→批次→确认→核销→送达 走通 | 17 / 0 |
| 3 | M6 计酬与仓配完成 | W3（12-28 ~ 01-03） | 有效日/月结 + 仓配全量 + B-02 | 10 / 0 |
| 4 | M7 测试通过 | W4 前半（01-04 ~ 01-06） | 43 条 TC 通过率 ≥90%，无 S1/S2 | 5 / 0 |
| 5 | M8 验收交付 | 01-07 ~ 01-08 | 演示通过、文档/代码冻结、答辩材料齐 | 1 / 0 |

### 8.5 初始工程化 Issue（40 条，已发布；2026-12-15 调整主责/截止）

- 按 `issues.csv` 逐行创建：标题 `[area] 动作：对象`；标签取 `area:* / type:* / prio:*`；里程碑按 M4–M8；正文含「Issue 编号 · 主责 · 预估 · 截止 · 依赖 / 验收标准 / 协作约定 / 关联文档」；
- **2026-12-15 调整（CN-018）**：团队改为 **4 人（A/B/C/D）**、截止改为 **W1–W4（DDL 2027-01-08）**；GitHub 上 40 条 Issue 的正文首行（主责/截止）与 5 个里程碑描述已同步；
- **I-00（#1）已关闭**并附完成说明（commit `096e62b`）；其余 39 条 open；
- Issue 编号 ↔ GitHub `#` 对照：

| Issue | # | Issue | # | Issue | # | Issue | # |
| --- | --- | --- | --- | --- | --- | --- | --- |
| I-00 | #1 | I-01 | #2 | I-02 | #3 | I-03 | #4 |
| I-04 | #5 | I-05 | #6 | I-10 | #7 | I-11 | #8 |
| I-12 | #9 | I-13 | #10 | I-14 | #11 | I-20 | #12 |
| I-21 | #13 | I-22 | #14 | I-23 | #15 | I-24 | #16 |
| I-25 | #17 | I-26 | #18 | I-30 | #19 | I-31 | #20 |
| I-32 | #21 | I-33 | #22 | I-34 | #23 | I-35 | #24 |
| I-36 | #25 | I-37 | #26 | I-40 | #27 | I-41 | #28 |
| I-42 | #29 | I-43 | #30 | I-44 | #31 | I-45 | #32 |
| I-50 | #33 | I-51 | #34 | I-52 | #35 | I-53 | #36 |
| I-54 | #37 | I-60 | #38 | I-61 | #39 | I-62 | #40 |

> 每周 Review 看板：`prio:P0` 未完成 → 进站会；`blocked` 必须写明被谁阻塞（依赖 Issue 已完成则去掉该标签）。

---

## 9 下一步（W1：2026-12-15 ~ 12-20）

1. **A**：确认看板/milestone 与本次 4 人调整一致；复核 I-00 自查输出（`07` §3.6 已归档）；在 W1 内完成 I-01/I-02/I-03/I-05 收尾并批准 PR；
2. **C**：W1 完成 I-10（bcrypt + JWT 签发 + 开启 `didian.auth.enabled`），C 的 W2 进入 I-11/I-12/I-40；
3. **B**：W1 完成 I-20（入库校验 + 库位推荐），W2 进入 I-21/I-30/I-31；
4. **D**：W1 准备前端工程骨架（Vue 3 + Element Plus + 按 09 原型/08 契约），W2 交 I-14（登录/我的/地址簿/申请与审核页）；
5. 每周五演示：W1 登录 + 入库可跑；**最终 DDL 2027-01-08 24:00**。
