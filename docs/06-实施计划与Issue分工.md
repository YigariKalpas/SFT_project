# 06 实施计划、Issue 分工与 DDL（截止）规划

> 依据：`01-需求规约.md`（v2.0 冻结）、`02-需求分析规约.md`、`03-概要设计规约.md`、`04-详细设计规约.md`、`05-测试规约.md`
> 现状：01–08 文档完成；代码骨架 74 个 Java 文件（I-00 第二轮已补全 28 组接口路由 + DTO/VO + 统一异常 + 鉴权拦截器 + 定时入口，Service 实现以 `TODO(I-xx)` 占位）；**I-00 环境构建已完成**（H2 + MySQL 8 + 自查脚本，12 tests / 冒烟 6 项 PASS，见 `07-I-00-环境构建与自查.md` §3.6 与 `08-接口约束规约.md`）
> 用途：把剩余开发工作拆成可领取的 Issue，明确**谁做、依赖谁、哪天交、验收看哪条 TC**

## 0 口径说明

- 本文的 **DDL = Deadline（截止时间）**，见 §5；
- **数据 DDL**（建表语句）已在 `code/src/main/resources/schema.sql`，属于 §5 W1 的任务，不在本文重复；
- 时间以 **W1–W10** 周为单位，示例起点 `2025-05-06（周一）`，实际起始日由团队改一次即可；
- 团队按 6 人设计（可伸缩到 3 或 9 人，见 §2.4）。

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

## 2 团队分工

### 2.1 角色与 Issue 归属（6 人）

| 角色 | 代号 | 负责模块 | 主要 Issue | 评审责任 |
| --- | --- | --- | --- | --- |
| 项目经理 | PM | 全局 | 计划、风险、周报、Issue 看板 | 组织评审、把关里程碑 |
| 需求/分析 | RE | 01/02 维护、验收用例 | 文档变更、B-02 复核语义 | 需求评审、验收测试 |
| 架构/详细设计 | ARCH | 03/04、infra | 数据库、拦截器、定时任务、CI | 设计评审、代码走查 |
| 后端-驿站与订单 | DEV1 | station / task | 入库、上架、取件码、批次、分配算法、确认改派 | 并发与幂等 review |
| 后端-用户与计酬 | DEV2 | user / billing | 登录、审核、排班、档位、有效日、月结 | 权限与金额 review |
| 前端与测试质量 | QA | 前端页面、05 测试 | 四端页面、43 条 TC、并发/非功能抽测 | 测试评审、缺陷跟踪 |

**一人一角，主责唯一**；ARCH/DEV1/DEV2 互为 backup（评审时交叉检查对方模块）。

### 2.2 协作节奏

| 节奏 | 时间 | 产出 |
| --- | --- | --- |
| Issue 领取 | 每周一 | 看板认领，状态改「进行中」 |
| 每日站会 | 10 min | 阻塞项（依赖未完成要当场说） |
| 代码合并 | 每周五 | 合并前必须跑通对应 TC，PR 带 TC 编号 |
| 评审 | 每两周 | 设计评审（W2、W6）+ 代码评审（W4、W8） |
| 演示 | 每周五 | 可运行增量（哪怕只是一个页面） |

### 2.3 角色→Issue 对照速查

- RE：I-01 文档变更登记、I-54 验收演示脚本、I-60/61 交付材料；
- ARCH：I-02~I-05、I-30~I-33 的设计把关、I-51 并发专项；
- DEV1：I-20~I-26、I-30~I-37；
- DEV2：I-10~I-14、I-40~I-45；
- QA：I-50~I-54、前端页面 Issue I-14、I-26、I-37、I-44。

### 2.4 人数伸缩

- **3 人**：合并为「PM+RE」「后端（ARCH 兼）」「前端+QA」，Issue 按 W1–W6 压缩，砍掉 B-02 复核与前端美化，只保 P0；
- **9 人**：按 §4 的 Issue 组各拆 2 人，增加「通知与站内信」「数据看板」两个角色。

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

| 里程碑 | 周 | 标志 |
| --- | --- | --- |
| M4 骨架可运行 | W1–W2 | 应用可启动，登录 + 入库最小闭环 |
| M5 主链路贯通 | W3–W4 | 发布→批次→确认→核销→送达 走通 |
| M6 计酬与仓配完成 | W5–W6 | 有效日/月结 + 仓配全量 + B-02 |
| M7 测试通过 | W7–W8 | 43 条 TC 通过率 ≥90%，无 S1/S2 |
| M8 验收交付 | W9–W10 | 演示通过、文档/代码冻结、答辩材料齐 |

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

## 4 Issue 清单（40 条）

> 预估单位：人日（d）。负责人用角色代号，实际名字在 GitHub 上 assign。
> 「截止」为建议交付周；`验收` 列对应 05 测试规约的 TC 编号。

### 4.1 基础设施（ARCH 主责）

| ID | 标题 | 主责 | 依赖 | d | 截止 | 验收 |
| --- | --- | --- | --- | --- | --- | --- |
| I-00 | [infra] 基本环境构建与自查：H2/MySQL 模式、脚本与种子数据 | ARCH | — | 1 | W1 | check-env PASS；12 条测试通过；H2/MySQL 冒烟 PASS（见 07 §3.6） |
| I-01 | [infra] 建库与种子数据：执行 schema.sql、准备测试数据 | ARCH | I-00 | 1 | W1 | 环境可连库；6 个账号 + 2 驿站 |
| I-02 | [infra] 统一响应与全局异常 + JWT 拦截器 | ARCH | I-01 | 2 | W2 | Result/BizException/401/403 生效 |
| I-03 | [infra] 配置项校验：派发/有效日/日薪/取件码参数 | ARCH | I-01 | 0.5 | W2 | 改配置不改代码即生效 |
| I-04 | [infra] 状态流水切面（status_flow）与操作日志 | ARCH | I-02 | 1.5 | W3 | 核销/结算/审核均有流水 |
| I-05 | [infra] CI：mvn test + 构建脚本 | ARCH | — | 1 | W2 | 每次推送自动跑测试 |

### 4.2 用户与权限（DEV2 主责）

| ID | 标题 | 主责 | 依赖 | d | 截止 | 验收 |
| --- | --- | --- | --- | --- | --- | --- |
| I-10 | [user] 注册/登录 + 密码 bcrypt + JWT 签发 | DEV2 | I-02 | 2 | W2 | TC-U-01~04 |
| I-11 | [user] 资料维护与地址簿 CRUD | DEV2 | I-10 | 1.5 | W3 | TC-U-05 |
| I-12 | [user] 勤工助学申请 + 站长审核（并发控制） | DEV2 | I-10 | 2 | W3 | TC-U-06~08 |
| I-13 | [user] 排班与可接单判定（今天有班才可确认） | DEV2 | I-12 | 1.5 | W3 | 排班后可见、未审核不可接单 |
| I-14 | [front] 登录、我的、地址簿、骑手申请与审核页 | QA | I-10~I-12 | 2.5 | W3 | 浏览器走通 U-01~U-03 |

### 4.3 驿站与仓配（DEV1 主责）

| ID | 标题 | 主责 | 依赖 | d | 截止 | 验收 |
| --- | --- | --- | --- | --- | --- | --- |
| I-20 | [station] 单条入库 + 拒小件/超重校验 | DEV1 | I-01 | 1.5 | W2 | TC-W-01、TC-O-02/03 |
| I-21 | [station] CSV 批量导入与错误清单 | DEV1 | I-20 | 2 | W3 | TC-W-02~04 |
| I-22 | [station] 库位推荐与上架（事务 + 唯一占用） | DEV1 | I-20 | 2 | W3 | TC-W-05/06 |
| I-23 | [station] 取件码生成、哈希校验与失败限流 | DEV1 | I-22 | 2 | W4 | TC-W-07~09 |
| I-24 | [station] 核销取件（扫码/人工两种方式）+ 流水 | DEV1 | I-23 | 1 | W4 | TC-W-10 |
| I-25 | [station] 滞留扫描（3/7 天）与退回 | DEV1 | I-24 | 1.5 | W4 | TC-W-11/12 |
| I-26 | [front] 站长入库/上架/取件/滞留页 | QA | I-20~I-25 | 3 | W4 | 站长端四页可操作 |

### 4.4 任务与订单（DEV1 主责，ARCH 评审算法）

| ID | 标题 | 主责 | 依赖 | d | 截止 | 验收 |
| --- | --- | --- | --- | --- | --- | --- |
| I-30 | [task] 发布代取：可代取校验 + 五档试算 + 落库 | DEV1 | I-20、I-40 | 2 | W3 | TC-O-01~03 |
| I-31 | [task] 批次生成与幂等（站点+窗口唯一） | DEV1 | I-30 | 1.5 | W3 | TC-O-04/05 |
| I-32 | [task] **分配算法**：件型分组合并 + 楼栋聚类 + 容量/公平排序 | DEV1 | I-31 | 3 | W4 | TC-O-04 分配正确；容量 6 分不超 |
| I-33 | [task] 确认/拒接/超时改派 + 改派上限 2 次转人工 | DEV1 | I-32 | 2 | W4 | TC-O-06~09 |
| I-34 | [task] 站长调配：改派、停单、人工调度 | DEV1 | I-33、I-13 | 2 | W5 | 批次页可改派；写流水 |
| I-35 | [task] 出发/送达/确认 + 24h 自动确认 | DEV1 | I-24 | 1.5 | W5 | TC-O-12/13 |
| I-36 | [task] 取消（待派发免费 / 已接单需站长同意） | DEV1 | I-33 | 1 | W5 | TC-O-14/15 |
| I-37 | [front] 学生任务页 + 骑手派发清单（倒计时/批量确认） | QA | I-30~I-33 | 3 | W4 | 学生下单到骑手确认走通 |

### 4.5 计价与结算（DEV2 主责）

| ID | 标题 | 主责 | 依赖 | d | 截止 | 验收 |
| --- | --- | --- | --- | --- | --- | --- |
| I-40 | [billing] 五档价配置 + 试算（M/L/F × 距离 × 易损） | DEV2 | I-01 | 2 | W3 | 试算 3–10 元；无匹配报错 |
| I-41 | [billing] 当日重量/件数统计与 23:59 有效日判定 | DEV2 | I-35 | 2 | W4 | TC-B-01~03、TC-B-08 |
| I-42 | [billing] 月度补助生成（有效日 × 100，封顶 15 天） | DEV2 | I-41 | 1.5 | W5 | TC-B-04~06 |
| I-43 | [billing] B-02 统计遗漏复核（补记/改判） | DEV2 | I-42 | 2 | W6 | TC-B-07 |
| I-44 | [front] 骑手今日进度 / 本月有效日 / 站长有效日页 | QA | I-41、I-42 | 3 | W5 | 进度条与日历可看 |
| I-45 | [billing] 争议处理（DISPUTED → SETTLED） | DEV2 | I-42 | 1.5 | W6 | 争议后禁止确认 |

### 4.6 测试、质量与交付（QA 主责，RE 协同）

| ID | 标题 | 主责 | 依赖 | d | 截止 | 验收 |
| --- | --- | --- | --- | --- | --- | --- |
| I-50 | [qa] 把 05 的 43 条 TC 落成 JUnit/H2 集成测试 | QA | I-10~I-45 | 4 | W6 | `mvn test` 覆盖 43 TC |
| I-51 | [qa] 并发与幂等专项（7 个并发点） | QA | I-50 | 2 | W6 | 并发用例全通过 |
| I-52 | [qa] 非功能抽测（性能/安全/可靠性） | QA | I-50 | 1.5 | W7 | 05 §4 指标达标 |
| I-53 | [qa] 回归与缺陷跟踪（缺陷单模板） | QA | I-50 | 2 | W8 | 无 S1/S2 未关闭 |
| I-54 | [qa] 验收脚本与种子数据（一键演示） | QA+RE | I-52 | 1.5 | W8 | 10 分钟演示走通 |

### 4.7 文档与交付（RE / PM）

| ID | 标题 | 主责 | 依赖 | d | 截止 | 验收 |
| --- | --- | --- | --- | --- | --- | --- |
| I-60 | [docs] CHANGELOG/STATUS 更新 + 答辩材料 | RE | 全部 | 2 | W8 | 台账与正文一致 |
| I-61 | [docs] 部署说明与 README 收口 | PM | 全部 | 1 | W8 | 新机按说明可跑 |
| I-62 | [docs] 导出 Word/PDF 与最终归档 | PM | I-60、I-61 | 1 | W9 | `export/` 为最终版 |

**合计**：40 条 Issue，约 **72.5 人日**（不含缓冲；含 I-00 环境构建 1 人日）；按 6 人 × 10 周 × 每周 3 个有效人日 ≈ 180 人日容量，连缓冲与文档/答辩在内也留有余量。
按角色分布：DEV1 13 条、DEV2 9 条、QA 9 条、ARCH 5 条、PM 2 条、RE 1 条。

---

## 5 DDL（截止）规划：W1–W10

| 周 | 日期（示例起点 2025-05-06） | 里程碑 | 必须完成 | 退出条件 |
| --- | --- | --- | --- | --- |
| W1 | 05-06 ~ 05-09 | 启动 | I-01、I-05；项目看板建好 | 数据库可连、CI 跑起来 |
| W2 | 05-12 ~ 05-16 | M4 骨架可运行 | I-02、I-03、I-10、I-20 | 登录 + 入库最小闭环 |
| W3 | 05-19 ~ 05-23 | 主链路 A | I-04、I-11~I-14、I-21/22、I-30/31、I-40、I-37 | 发布 → 批次生成；试算正确 |
| W4 | 05-26 ~ 05-30 | M5 主链路贯通 | I-23~I-26、I-32/33、I-41、I-44 | 发布→派发→确认→核销→送达 |
| W5 | 06-02 ~ 06-06 | 计酬与仓配 | I-34~I-36、I-42、I-45、I-44 | 有效日 + 月结 + 站长调配可用 |
| W6 | 06-09 ~ 06-13 | M6 功能完成 | I-43、I-50、I-51 | 43 条 TC 全绿，含并发 |
| W7 | 06-16 ~ 06-20 | 质量 | I-52、I-53 | 性能/安全抽测通过；无 S1/S2 |
| W8 | 06-23 ~ 06-27 | M7 测试通过 | I-53、I-54、I-60、I-61 | 回归通过；文档/README 齐 |
| W9 | 06-30 ~ 07-04 | 缓冲与彩排 | I-62、演示彩排；修复缺陷 | 演示 10 分钟一次走通 |
| W10 | 07-07 ~ 07-11 | **M8 验收交付** | 最终归档、答辩、提交 | 全部退出准则满足 |

### 5.1 关键路径

```
I-01 → I-20 → I-30 → I-31 → I-32 → I-33 → I-35 → I-41 → I-42 → I-54
（建库 → 入库 → 发布 → 批次 → 分配 → 确认 → 送达 → 有效日 → 月结 → 演示）
```

**关键路径上的任何延迟都直接推后交付**——I-32（分配算法）与 I-41（有效日判定）是最容易卡住的两个点，ARCH 必须在 W3 提前把算法细节评审掉。

### 5.2 依赖图（简化）

```
I-01 ─┬─ I-02 ─ I-10 ─ I-11~14
      ├─ I-20 ─ I-21/22 ─ I-23 ─ I-24 ─ I-25
      ├─ I-40 ─ I-30 ─ I-31 ─ I-32 ─ I-33 ─ I-34/36
      │                    └───── I-35 ─ I-41 ─ I-42 ─ I-43/45
      └─ I-05
I-50 依赖 I-10~I-45 全部完成（W5 末开始）
```

### 5.3 风险缓冲

| 风险 | 影响 | 应对 | 缓冲位置 |
| --- | --- | --- | --- |
| 分配算法比预期难（I-32） | 主链路整体后移 | W3 先做「无聚类的最小可用版」，W4 再补聚类 | W9 |
| 有效日/月结的对账错误 | 金额口径返工 | W4 先写 20 kg/10 件边界测试 | W8–W9 |
| 前端页面串行做不完 | 演示缺页面 | QA 从 W3 起逐页交付，不等后端全部完成 | W8 |
| 需求变更 | 影响 01 冻结 | 走 CN 单（见 CHANGELOG），不直接改 01 | 每次变更需评审 |

---

## 6 数据 DDL（建表）说明

- 文件：`code/src/main/resources/schema.sql`，14 张表：`user`、`address`、`rider_profile`、`shift`、`station`、`slot`、`parcel`、`batch`、`task_order`、`pricing_rule`、`workday`、`settlement`、`status_flow`、`message`；
- 唯一约束：`uk_slot_parcel`、`uk_parcel_station_waybill`、`uk_batch_station_window`、`uk_workday_rider_day`、`uk_settlement_rider_month`；
- 执行时机：**W1**（I-01），此后表结构变更必须走 CN 单（并同步 03 §2.6 与 04 §4）；
- 种子数据（I-00 已落地双版本：H2 版 `code/src/main/resources/data-h2.sql` 与 MySQL 8 版 `code/src/main/resources/data-mysql.sql`，两版逐行等价）：2 驿站（东区/南区）、6 账号（admin / station1 / station2 / student1 / student2 / rider1）、1 骑手档案 + 1 条今日排班、5 槽位、5 件包裹（M/L/F）、5 档价、2 条待派任务、1 条站内信；明细见 `07-I-00-环境构建与自查.md` §6 与根 `README.md`。

---

## 7 里程碑验收（与 05 退出准则对齐）

| 里程碑 | 验收 |
| --- | --- |
| M4 | 应用启动；登录 + 单条入库成功 |
| M5 | 发布→批次→确认→核销→送达 端到端；试算 3–10 元 |
| M6 | 有效日（≥20 kg 或 ≥10 件）+ 月结（×100、封顶 15）+ 仓配全量；43 TC 通过 |
| M7 | 无 S1/S2；性能/安全抽测通过；回归通过 |
| M8 | 演示 10 分钟一次走通；文档/代码/台账一致；答辩 |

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

| # | 里程碑 | 周 | 标志 | open/closed |
| --- | --- | --- | --- | --- |
| 1 | M4 骨架可运行 | W1–W2 | 应用可启动，登录 + 入库最小闭环 | 6 / 1 |
| 2 | M5 主链路贯通 | W3–W4 | 发布→批次→确认→核销→送达 走通 | 18 / 0 |
| 3 | M6 计酬与仓配完成 | W5–W6 | 有效日/月结 + 仓配全量 + B-02 | 9 / 0 |
| 4 | M7 测试通过 | W7–W8 | 43 条 TC 通过率 ≥90%，无 S1/S2 | 5 / 0 |
| 5 | M8 验收交付 | W9–W10 | 演示通过、文档/代码冻结、答辩材料齐 | 1 / 0 |

### 8.5 初始工程化 Issue（40 条，已发布）

- 按 `issues.csv` 逐行创建：标题 `[area] 动作：对象`；标签取 `area:* / type:* / prio:*`；里程碑按 M4–M8；正文含「Issue 编号 · 主责 · 预估 · 截止 · 依赖 / 验收标准 / 协作约定 / 关联文档」；
- **I-00（#1）已关闭**并附完成说明（commit `096e62b`，见 `07` §3）；其余 39 条 open；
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

## 9 下一步（W1 第一件事）

1. PM 建看板与 milestone；
2. ARCH 复核 I-00 自查输出（`07-I-00-环境构建与自查.md` §3，`check-env` / `mvn test` / H2 冒烟 / MySQL 冒烟 PASS 已归档），再把 MySQL 初始化纳入正式流程（I-01，`mysql-init.ps1` 已可用）；
3. DEV1/DEV2 分别领 I-20 与 I-10，W2 末交出「登录 + 入库」最小闭环。
