# 06 实施计划、Issue 分工与 DDL（截止）规划

> 依据：`01-需求规约.md`（v2.0 冻结）、`02-需求分析规约.md`、`03-概要设计规约.md`、`04-详细设计规约.md`、`05-测试规约.md`
> 现状：01–15 文档完成；代码骨架 74 个 Java 文件（I-00 第二轮已补全 28 组接口路由 + DTO/VO + 统一异常 + 鉴权拦截器 + 定时入口，Service 实现以 `TODO(I-xx)` 占位）；**I-00 环境构建已完成**（H2 + MySQL 8 + 自查脚本，12 tests / 冒烟 6 项 PASS）；**团队 4 人（A/B/C/D），DDL 2027-01-08（W1–W4）**；**2026-12-18：新增 I-06~I-08（启动/口径冻结）与 I-63~I-67（文档校验与过程管理控制，见 `12`）；共 48 条 Issue；账号已按主责发派（A=YigariKalpas / B=Rayrayrayray35 / C=Booooyy / D=zzih1205，A 19 / B 12 / C 9 / D 8 全部已 assign）；当前 2 closed / 46 open（I-07/I-08 于 CN-027 重新打开，待 2026-12-18 24:00 冻结后关闭）；**15-PR与Issue提交反馈规范（CN-028）**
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
| common | `Result<T>`、`BizException`、`PageResult<T>`、`ErrorCode`（16 个错误码；CN-030 新增 1003 登录锁定）、`GlobalExceptionHandler`（400/401/403/429/500 映射） |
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
| **A** | 组长：PM + RE + ARCH | 工程/基建、分配算法、集成测试、文档与过程控制 | 19 条 / **23.5 d** | 计划/看板/风险、需求与设计文档、I-00~I-05 基础设施、I-06~I-08 启动与口径冻结、I-63~I-67 文档校验与过程管理控制（Gate/评审/度量/接口-文档一致性）、I-32 算法评审与实现、I-50 TC 集成测试、I-60~I-62 文档与导出 | 组织评审、里程碑把关、PR 批准 |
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

> **协作看板（A 端）**：`docs/dashboard/index.html`（由 `code/scripts/dashboard.ps1` 从 `issues.csv` + GitHub 实时状态生成；状态由 `状态：推进中/待评审/已收尾` 与 `blocked` 标签驱动）。

### 2.3 代号 → Issue 速查

- **A**：I-00、I-01、I-02、I-03、I-04、I-05、I-06、I-07、I-08、I-32、I-50、I-60、I-61、I-62、I-63、I-64、I-65、I-66、I-67
- **B**：I-20、I-21、I-22、I-23、I-24、I-25、I-30、I-31、I-33、I-34、I-35、I-36
- **C**：I-10、I-11、I-12、I-13、I-40、I-41、I-42、I-43、I-45
- **D**：I-14、I-26、I-37、I-44、I-51、I-52、I-53、I-54

### 2.4 人数伸缩（说明）

- 本课程按 **4 人（A/B/C/D）**设计（全量 78.0 人日，见 §4 合计与 §5.3 裁剪清单）；
- 若减到 **3 人**：优先把 D 的 I-52/I-53 并给 A、C 的 I-45 后置（§5.3），总量降到 ≈69 人日，按 W1–W4 仍可完成保底范围；
- 若加到 **6 人及以上**：按 §4 中 B（station/task）、C（user/billing）、D（front/qa）再各拆 1 人，恢复 6 个原角色。

### 2.5 四人分工界限（谁负责 / 谁不碰 / 交接与评审）

> 原则：**主责唯一、边界清晰、可交叉阅读不可越界修改**。任何人可读全仓库；**修改**限本人名下目录/模块；跨边界改动走 PR + owner 复核。**账号映射（2026-12-18 团队确认）**：**A = YigariKalpas、B = Rayrayrayray35、C = Booooyy、D = zzih1205**；48 条 Issue 已按主责 assign（A 19 / B 12 / C 9 / D 8；B 已于 2026-12-19 接受邀请并由 A 补 assign，CN-030）；确需调整由 A 改 assign 并在 #41 公示；逐条 @ 提醒见 #41/#42/#43 与各任务 Issue 评论。
>
> **职责分工表（微信复制版）见 `14-四人职责分工表（微信复制版）.md`**：§1 可整段复制发微信群（纯文本），§2 为表格版（职责总表 / Issue 明细 / 周内分布），§3 文件归属速查，§4 决策与审批边界；**PR/Issue 提交与反馈最小要素见 `15-PR与Issue提交反馈规范.md`（缺项退回）**。

| 代号 | 独占修改范围（谁写归谁） | 明确不碰（只读/提 Issue） | 跨边界交接与评审 |
| --- | --- | --- | --- |
| **A** | `docs/` 全部文档（01–15、CHANGELOG、STATUS、README）、`docs/export/`、`docs/ui/`、`docs/图片/`、`docs/records/`；`code/scripts/`；`code/pom.xml`；`code/src/main/resources/application*.yml`、`schema*.sql`、`data-*.sql`；`code/src/main/java/com/didian/common/**`、`config/**`；`.github/**`；`src/test/java/com/didian/ApiContractTest.java`、`EnvSmokeTest.java`；I-32 算法实现文件 | B/C/D 的模块业务实现（task/station/user/billing/notify 源码）；`code/frontend/**`；D 的 QA 测试目录 | B/C/D 的 PR 由 A 批准（`main` 合入需 1 review）；A 的 PR 由 B/C/D 任一 review。表/字段/种子变更由 A 统一提交（B/C/D 提需求 + 影响面） |
| **B** | `code/src/main/java/com/didian/station/**`（**全部**）；`code/src/main/java/com/didian/task/**`（**除 I-32 算法文件**：A 实现，B 复核）；`src/test/java/com/didian/station/**`、`task/DispatchServiceTest.java` 及 task 模块单测 | user/billing/notify 源码；common/config、pom/yml、schema/种子、scripts；`code/frontend/**`；文档正文（可评论/提 PR 建议，A 提交） | 跨模块调用只走对方 Service 公开方法（不改对方源码）；I-32 的 A PR 由 B 复核；测试数据/种子缺由 B 提给 A；接口字段疑问以 `08` 为准、变更走 CN（A 批准） |
| **C** | `code/src/main/java/com/didian/user/**`；`billing/**`；`notify/**`；`src/test/java/com/didian/user/**`、`billing/**`（`WorkdayServiceTest` 归 C 维护，A 可加 API 级断言） | station/task 源码；common/config、pom/yml、schema/种子、scripts；`code/frontend/**`；文档正文 | 金额/有效日口径变更 = C 提 CN + A 复核；登录成功后 **通知 A 把 `didian.auth.enabled` 改 true 并删过渡参数**（C 不改 yml）；表/种子由 A 改 |
| **D** | `code/frontend/**`（新建：Vue 3 + Vite + Element Plus）；`docs/图片/ui/**`（新截图）；QA 产物：`src/test/java/com/didian/qa/**`（新建，集成/并发/回归测试）、`05` TC 映射与测试报告素材 | **Java 业务源码**（只读；问题提 Issue `type:bug` 给 owner，附最小复现）；后端配置/表/种子；文档正文 | 前端接口按 `08` 契约、页面按 `09` 原型，不等后端（mock 先行）；后端字段/错误码不一致 → 提 Issue 给对应 owner（B/C）并抄 A；PR 需 A 批准 |

**共同规则**：
1. **分支归属与推送限制**：任务分支从对应 `feature/<area>` 切出（`infra`/`docs`→A；`station`/`task`→B；`user`/`billing`→C；`front`/`qa`→D），PR 合回所属分支或 `develop`；**`main` 与 `develop` 均禁止直接 push，必须走 PR + 1 个 approving review**（`main` 另需解决对话）；里程碑收口 `develop → PR → main`；`feature/*` 与任务分支可自由 push（`feature/*` 由 ruleset 禁删/禁非快进；任务分支合并后自动删除）；任何分支禁止强推（详见 §8.2）。
2. **接口/字段/表/错误码**：以 `03 §2.3`、`04 §5.2/§5.5`、`08` 为唯一契约；2026-12-18 24:00 冻结后变更只走 **CN 单** + A 批准 + 影响 owner 确认，只允许向后兼容新增。
3. **文档**：`01`–`05` 只读（改须 CN 单 + 评审）；`06`–`15`、README、STATUS、CHANGELOG 由 A 统一提交；B/C/D 通过 Issue 评论 / PR 建议提供素材。
4. **测试**：各 owner 在 PR 内为本模块补单测/接口断言；05 的 43 条 TC 编号映射与 QA 汇总归 D；A 的 I-50 负责 TC 落地协调，不直接改 B/C 模块测试文件。
5. **阻塞升级**：阻塞超过 4 小时 → 站会上说并在 Issue 打 `blocked` 标签；涉及需求/口径的争议 → A 决定并开 CN 单；不得静默改口径。
6. **不越界判定**：PR 修改了非本人范围的文件且未获对应 owner 在 PR 中确认 → A 不予批准（先补 review 再合）。
7. **PR/Issue 反馈最小要素**：PR 提交按 `15 §2.3` 的 P1–P10、PR 评审按 §2.6 的 R1–R8、Issue 进展/阻塞/完成/缺陷反馈按 §3.2–§3.5 的 F1–F8 / B1–B7；缺项由评审退回；模板见 `.github/`。

### 2.6 口径冻结时间与规则（接口 + 写作，硬约束）

> 依据：`I-07`（接口口径冻结）与 `I-08`（写作口径冻结）；**统一基本口径冻结 DDL：2026-12-18（今晚）24:00 生效**；评审确认截止 **2026-12-18 20:00**（原 12-19 方案提前）。I-06 已关闭（12-18）；**I-07/I-08 于 12-18 重新打开（open，CN-027）待冻结**：B/C/D 于 20:00 前在 #42/#43 评论确认或提修正 PR，20:00–24:00 A 汇总修订并记 CN，24:00 冻结生效后关闭；逾期视为按 08/06 现状确认冻结。

| 口径 | 范围 / 冻结对象 | 责任人 | 评审确认（B/C/D） | **冻结时间** | 冻结后变更 |
| --- | --- | --- | --- | --- | --- |
| **接口口径**（I-07） | `03 §2.3` 28 组接口的路径/方法/编号、`04 §5.2/§5.5` DTO/VO 与 Controller 映射、`08` §2–§9（响应/错误码/校验/鉴权/幂等/命名冲突裁决/兼容别名、过渡参数） | A（起草与汇总） | 12-18 20:00 前确认各自模块（B：station/task；C：user/billing/notify；D：front/qa 与可测试性） | **2026-12-18 24:00** | 开 **CN 单**（`docs/CHANGELOG.md`），A 批准 + 影响 owner 确认；只允许**向后兼容新增**（新接口/新字段/新错误码），不删除或改语义；骨架兼容别名（`/api/task/batch/run`）保留至 I-05 后在 CN 中移除 |
| **写作口径**（I-08） | 清单见下表 8 类；落在 `06` 本节 + `01/02/03/04/05` 头部与模板 | A（起草与汇总） | 12-18 20:00 前确认 | **2026-12-18 24:00** | 变更走 CN 单；低影响（措辞/示例）可由 A 在周会公告并回写 CN 附录 |

**写作口径冻结清单（8 类）**：
1. **术语表**：递点（DiDian）、驿站（station）、学生、骑手（rider，勤工助学岗位）、站长（station master，单级审核）、代取任务（task_order）、批次（batch，15 分钟窗口）、件型（M 中件 / L 大件 / F 易损件；普通小件不自建代取）、档位（五档 3/5/6/8/10 元）、有效工作日（VALID；≥20 kg 或 ≥10 件）、结算单（settlement，月度）、待派发/已派发/已接单（确认）/已取件/配送中/已送达/已完成/已取消/MANUAL。
2. **编号规则**：需求/用例 `UC`/`U-01`、`O-01`…（01/02）；接口编号 `(1)–(28)`（03/08）；Issue `I-00`…（06/CSV）；TC `TC-U/O/W/B nn`（05）；变更单 `CN-xxx`（CHANGELOG）；表 `uk_*`/`idx_*`；文档 `01`–`11`。
3. **状态与枚举**：全大写字符串，任务/结算/骑手状态与 01/03 一致；`WORKDAY` 仅 `VALID`；错误码只用 08 §4 的 16 个码（含 1003 登录锁定），新增须 CN。
4. **金额与时间格式**：金额两位小数、单位元；日期 `yyyy-MM-dd`、时间 `HH:mm`、时间戳 ISO-8601 `yyyy-MM-ddTHH:mm:ss`、月份 `yyyy-MM`；时区 Asia/Shanghai；ID 用 long。
5. **文档结构与模板**：四份规约 + 05 沿用 demo 结构（修订历史、六段式用例、接口三段式、数据库四段式）；新增文档按本系列风格（头部：依据/状态/关联；表格化；可追溯引用）。
6. **图表规范**：Mermaid 源码入文档（`curve: linear` + 统一配色 classDef）；图必须有标题、要素说明与"结论句"；导出时保留源（PNG 放 `docs/图片/ui|uml|survey`）。
7. **引用与追溯**：需求/用例 ↔ 接口编号 ↔ 表/字段 ↔ TC ↔ Issue 互相引用；变更记录须写"影响范围（01→09 + 代码/测试）+ 验证方式 + 回退点"。
8. **协作写法**：Issue 标题 `[area] 动作：对象`；commit `<type>(<area>): <动作> (I-xx)`；分支 `feature/<area>` + `feat|fix|docs|test/I-xx-<slug>`；PR 描述必含"关联 Issue / 改动 / 验证方式 / DoD 检查"；讨论结论落到 Issue 评论或文档 CN，不只在群里说。

> **逾期规则**：12-18 24:00 未提出异议即视为确认冻结（I-07/I-08 已重新打开 open，冻结生效后关闭；CN-027）；此后任何接口/字段/写作口径变更都必须走 CN 单（不接受"先做后补"）；因冻结产生返工由提出方负责。
>
> **2026-12-20 冻结决议**：全员反馈（C/D/B）已汇总并裁决，见 `docs/records/口径冻结决议-2026-12-20.md`（CN-030）；拟 **2026-12-20 18:00** 无异议即冻结生效，之后按本规则走 CN 单。
>
> **2026-12-20 冻结前最终核对**：接口/UC/文档一致性核对结果见 `docs/records/口径冻结前最终核对-2026-12-20.md`（CN-033）：28 组接口编号一致、MUST 冲突清零、采用“Issue 四人设计裁决优先”规则。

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
| `prio:P0 / P1 / P2` | 优先级（P0 必须先做；P1 重要；P2 一般） |
| `prio:critical` | **最高优先级（P0 之上）**：启动/口径冻结/阻断级，立即处理（由 A 标注/移除） |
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

每条 Issue 必须满足 5 条才算关闭：

1. 代码合并到 `main`，`mvn test` 全绿；
2. 对应 TC 编号（见 §4「验收」列）已实现或已手工验证通过；
3. 涉及接口的，已与 03 §2.3 编号对齐；涉及表的，与 `schema.sql` 一致；
4. PR 描述里写了「怎么验证」（命令 / 测试类 / 页面路径）。
5. 按 `15` 填写 PR 描述/评审评论/Issue 反馈的最小要素（缺项退回；完成/关闭反馈见 `15 §3.4`）。

### 3.5 关联与引用

- 每条 Issue 在正文写：`关联用例：O-02`、`关联 TC：TC-O-04~09`、`关联章节：03 §2.3(13)(14)`；
- 依赖写 `depends on #I-xx`，未完成不得领取。

### 3.6 PR 提交与 Issue 反馈最小要素（CN-028）

详见 `15-PR与Issue提交反馈规范.md`：

- **PR 提交**（15 §2.3）：P1 关联 Issue、P2 背景与目标、P3 改动内容、P4 验证证据、P5 影响面、P6 口径/CN、P7 风险与回退、P8 评审责任、P9 后续与限制、P10 质量与安全；标题 `<type>(<area>): <动作> (I-xx)`；
- **PR 评审评论**（15 §2.6）：R1 结论、R2 位置、R3 严重度、R4 问题与依据、R5 期望修复与验证、R6 责任人与截止、R7 复审要求、R8 已核对证据（通过也要写）；禁止只写 LGTM；
- **Issue 新建/反馈**（15 §3.1–§3.6）：新建至少 I1–I7；进展反馈 F1–F8（状态/完成/证据/未完成/阻塞/下一步/口径/自检）；阻塞、完成关闭、缺陷 B1–B7、提问/争议各有最小要素；
- **模板**：`.github/PULL_REQUEST_TEMPLATE.md`、`.github/ISSUE_TEMPLATE/{task,bug_report,progress_feedback}.yml`；缺项由评审退回（Request changes）。

---

## 4 Issue 清单（48 条，4 人分区）

> 预估单位：人日（d）。**负责人代号与 GitHub 账号：A=YigariKalpas、B=Rayrayrayray35、C=Booooyy、D=zzih1205（2026-12-18 团队确认；48 条已按主责 assign：A 19 / B 12 / C 9 / D 8）**；「截止」为周次（W1–W4）或具体日期（启动模块 2026-12-18 ~ 12-29）；`验收` 列对应 05 测试规约的 TC 编号。
> 依赖列为前置 Issue（未完成不得领取）；**I-06 已关闭（12-18，prio:critical）；I-07/I-08 重新打开（open，待 12-18 24:00 冻结生效后关闭；CN-027）**；**统一基本口径冻结 DDL：2026-12-18（今晚）24:00 生效**（20:00 前 B/C/D 在 #42/#43 确认或提修正 PR；冻结后变更走 CN 单）；启动模块 DDL 细化见 §5 与 `13`。

### 4.1 A · 组长（工程/架构/集成测试/文档与过程控制）

> 基础设施、分配算法把关、TC 集成测试、文档与交付、启动与口径冻结、文档校验与过程管理控制（I-63~I-67）；**19 条 · 23.5 人日**

| ID | 标题 | 主责 | 依赖 | d | 截止 | 验收 |
| --- | --- | --- | --- | --- | --- | --- |
| I-00 | [infra] 基本环境构建与自查：H2/MySQL 模式、脚本与种子数据 | A | — | 1 | W1 | check-env PASS；12 条测试通过；H2 冒烟 6 项 PASS；README 环境需求已归纳（见 07 §3.6） |
| I-01 | [infra] 建库与种子数据：执行 schema.sql、准备测试数据 | A | I-00 | 1 | 2026-12-19 | MySQL 8 可连库并初始化（mysql-init.ps1）；6 个账号 + 2 驿站 |
| I-02 | [infra] 统一响应与全局异常 + JWT 拦截器 | A | I-01 | 2 | 2026-12-18 | Result/BizException/401/403 生效 |
| I-03 | [infra] 配置项校验：派发/有效日/日薪/取件码参数 | A | I-01 | 0.5 | 2026-12-19 | 改配置不改代码即生效 |
| I-04 | [infra] 状态流水切面（status_flow）与操作日志 | A | I-02 | 1.5 | W2 | 核销/结算/审核均有流水 |
| I-05 | [infra] CI：mvn test + 构建脚本 | A | — | 1 | 2026-12-19 | 每次推送自动跑测试 |
| I-06 | [infra] 项目启动：启动会、协作基线与账号/看板确认 | A | — | 0.5 | 2026-12-18 | 启动会完成；4 人分工界限与口径冻结时间确认；账号已发派（A=YigariKalpas / B=Rayrayrayray35 / C=Booooyy / D=zzih1205；48/48 已 assign）；GitHub 看板/里程碑确认；飞书启动说明已发（见 11） |
| I-07 | [docs] 接口口径冻结：03 §2.3 / 04 §5.2 / 08 复核并评审签字 | A | I-06 | 1 | 2026-12-18 | 28 组接口路径/方法/字段/错误码/鉴权/幂等与 08 一致；B/C/D 于 2026-12-18 20:00 前评审确认；2026-12-18 24:00 冻结，之后变更走 CN 单；附加强化：I-67 |
| I-08 | [docs] 写作口径冻结：术语/编号/模板/格式与写作规范 | A | I-06 | 0.5 | 2026-12-18 | 术语表/编号规则/状态名/金额时间格式/图表引用/模板与修订历史规范完成；B/C/D 于 2026-12-18 20:00 前评审确认；2026-12-18 24:00 冻结；附加强化：I-63/I-64/I-66（W2）、I-65（W3） |
| I-32 | [task] 分配算法：件型分组合并 + 楼栋聚类 + 容量/公平排序 | A | I-31 | 3 | W3 | TC-O-04 分配正确；容量 6 分不超 |
| I-50 | [qa] 把 05 的 43 条 TC 落成 JUnit/H2 集成测试 | A | I-10..I-45 | 4 | W4 | mvn test 覆盖 43 TC |
| I-60 | [docs] CHANGELOG/STATUS 更新 + 答辩材料 | A | — | 2 | W3 | 台账与正文一致 |
| I-61 | [docs] 部署说明与 README 收口 | A | — | 1 | W3 | 新机按说明可跑 |
| I-62 | [docs] 导出 Word/PDF 与最终归档 | A | I-60,I-61 | 1 | W4 | export 为最终版 |
| I-63 | [docs] 文档自动检查脚本 check-docs：术语/编号/链接/图片/CN 校验 | A | I-08 | 1 | 2026-12-23 | check-docs.ps1 可运行：校验 01–12 必需章节/术语黑名单与必需词/编号唯一/链接与图片存在/CN 唯一；PASS/FAIL；失败 exit 1；建议接入 I-05 CI |
| I-64 | [docs] 评审记录、评审检查单与缺陷/周报模板（过程管理控制） | A | I-06 | 0.5 | 2026-12-23 | docs/12 §5 模板齐（REV/DEF/SQA/周报/风险）；W2 至少 1 份评审记录实例 |
| I-65 | [docs] 过程度量脚本 metrics：Issue/TODO/测试/TC/周工作量统计 | A | I-05 | 0.5 | 2026-12-29 | metrics.ps1 输出 Issue 状态/按人分布、TODO(I-xx) 数、测试数、TC 覆盖、周工作量；结果写入 STATUS 度量段 |
| I-66 | [docs] 质量门禁 Gate（M4–M8）与 SQA 审计检查单 | A | I-64 | 0.5 | 2026-12-23 | docs/12 §3/§4/§5.3 落地；M4–M8 每个 Gate 有 REV 结论与 SQA 审计记录；不符合项有整改 Issue |
| I-67 | [docs] 接口-文档一致性脚本：Controller 路由 ↔ 08 §7 ↔ 03 §2.3 ↔ 04 DTO | A | I-07 | 1 | 2026-12-23 | check-api-doc.ps1 扫描 Controller 映射与 08 §7 清单、03 §2.3 编号、04 DTO 名并输出差异报告；冻结后清单变更走 CN |

### 4.2 B · 后端-驿站与任务

> station（入库/上架/取件码/核销/滞留）+ task（发布/批次/确认改派/状态流转）；**12 条 · 20 人日**（B 12 条已由 A 补 assign；@ 提醒见 #41/#42/#43 评论）

| ID | 标题 | 主责 | 依赖 | d | 截止 | 验收 |
| --- | --- | --- | --- | --- | --- | --- |
| I-20 | [station] 单条入库 + 拒小件/超重校验 | B | I-01 | 1.5 | 2026-12-19 | TC-W-01、TC-O-02/03 |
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
| I-10 | [user] 注册/登录 + 密码 bcrypt + JWT 签发 | C | I-02 | 2 | 2026-12-20 | TC-U-01~04 |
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

**合计**：48 条 Issue，**78.0 人日**；其中**已完成关闭 2 条**（I-00 1.0、I-06 0.5 = **1.5 人日**；I-07/I-08 共 1.5 人日于 CN-027 重新打开，待 2026-12-18 24:00 冻结后关闭），**剩余 46 条 / 76.5 人日**；按 4 人剩余分摊：**A 22.0（17 条）/ B 20（12 条）/ C 16（9 条）/ D 18.5（8 条）人日**；周分布（剩余）：W1 9.5、W2 18.0、W3 32.5、W4 16.5 人日。

**容量与前提**：4 人 × 4 周（W1–W4，2026-12-15 → 2027-01-08）× 每周约 4.5 有效人日 ≈ **72 人日**，剩余 76.5 人日，**余量约 -4.5 人日**；因此① W4 为冲刺+收尾周（01-04 ~ 01-08，含周末投入，C 在 W4 无 due 项、支援 D 的 I-53/I-54）；② 需启用 §5.3 的 P2 裁剪清单（最多可省 ~9 人日 → 保底 ≈67.5 人日）；③ 启动项 I-06 已于 12-18 关闭（0.5 人日）；I-07/I-08 重新打开待今晚 24:00 冻结（1.5 人日）；**统一基本口径冻结 DDL 2026-12-18 24:00**；④ 启动模块 DDL（具体日期）：I-02 2026-12-18、I-01/I-03/I-05/I-20 2026-12-19、I-10 2026-12-20、I-63/I-64/I-66/I-67 2026-12-23、I-65 2026-12-29；⑤ 跨端接口以 08 为准、页面以 09 原型为准。

---

## 5 DDL（截止）规划：W1–W4（2026-12-15 → 2027-01-08）

> 团队 4 人（A/B/C/D）；总工作量 78.0 人日；周期 4 周；**最终 DDL 2027-01-08（周五）24:00**。
> 周定义（含周末，按课程项目每日可投入半天~全天的强度）：W1 12-15~12-20（6 天，启动周）；W2 12-21~12-27；W3 12-28~01-03（含元旦）；W4 01-04~01-08（5 天，冲刺+收尾）。

| 周 | 日期 | 里程碑 | 必须完成（按 owner） | 退出条件 |
| --- | --- | --- | --- | --- |
| W1 | 2026-12-15 ~ 12-20 | M4 骨架可运行 | A：**I-00✓、I-06✓**（已关闭）；**I-07/I-08 open（12-18 24:00 冻结后关闭）、I-02（2026-12-18 今天）→ I-01/I-03/I-05（2026-12-19）**；C：**I-10（2026-12-20）**；B：**I-20（2026-12-19）** | 登录 + 入库最小闭环；脚本/CI 可用；**统一基本口径冻结 DDL 2026-12-18 24:00 生效** |
| W2 | 12-21 ~ 12-27 | 主链路 A + 文档强化 | A：I-04、**I-63/I-64/I-66/I-67（2026-12-23 前；文档校验/模板/Gate/接口-文档一致性）**；B：I-21/I-30/I-31；C：I-11/I-12/I-40；D：I-14 | 试算 3–10 元；发布→批次；登录/申请页可用；**文档校验脚本 PASS、评审/缺陷模板与 Gate 检查单就绪** |
| W3 | 12-28 ~ 01-03 | M5 贯通 + M6 基本完成 | A：I-32/I-60/I-61/**I-65（度量脚本，2026-12-29 前）**；B：I-22/I-23/I-24/I-33/I-35；C：I-13/I-41/I-42/I-43/I-45；D：I-26/I-37/I-44 | 发布→派发→确认→核销→送达 端到端；有效日/月结/仓配 |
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
| 4 人×4 周容量 ≈ 72 人日，剩余 76.5 人日（总 78.0，已完成 1.5），**余量 -4.5 人日** | 任一延期都会挤压 W4 | W4 为冲刺周（含周末），A 每日同步 burn-down；**须启用裁剪清单** | W4 5 天 |
| 文档强化项（I-63~I-67，3.5 d）占用 A 的 W2/W3 | A 负载升至 W2 4.5 / W3 6.5 人日 | 脚本类 I-63/I-67 先交最小版（打印校验清单即可）；I-65 可后置到 W4 或由 C 支援 | W3 末评估 |
| 基本口径冻结待 12-18 24:00 生效（I-07/I-08 已重新打开；I-06 已关闭） | 初始口径若需修正 → 返工风险 | 冻结生效后：接口/写作口径变更只走 CN 单（A 批准 + 影响 owner 确认，仅向后兼容新增） | 24:00 冻结后关闭 I-07/I-08 |
| 分配算法（I-32，A）难 | 主链后移 | W2 末评审算法；W3 先「无聚类最小版」，聚类作为可选增强 | W3 中 |
| 有效日/月结（I-41/42，C）对账错误 | 金额口径返工 | W3 先写 20 kg/10 件边界测试（`WorkdayServiceTest` 已 4 条） | W3 内 |
| 前端页面（D）串行做不完 | 演示缺页面 | 按 09 原型（已定稿）模板化批量实现，接口按 08 契约先接 mock；后端并行 | W2–W3 |
| 进度吃紧（W3 末评估） | 无法全量交付 | **P2 裁剪清单（按顺序）**：① I-45 争议处理（1.5 d，后置为「确认流程 + 提示」）② I-43 B-02 统计遗漏复核（2 d，降为记录型需求）③ I-52 非功能抽测（1.5 d，只做安全/慢查询抽检）④ I-34 站长调配（2 d，保留改派/停单最小版）⑤ I-53 回归（2 d，改为冒烟 + 关键路径回归） | 最多省 ~9 人日，保底 ≈67.5 人日 |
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
| `develop` | 集成分支 | `main` | 任务/模块 PR 合入（必须 PR + 1 review） | 日常集成；受保护（禁直接 push） |
| `feature/infra`、`feature/user`、`feature/station`、`feature/task`、`feature/billing`、`feature/front`、`feature/qa`、`feature/docs` | 模块分区长期分支（8 条，与 `area:*` 标签一一对应） | `develop` | PR 合入 `develop` | 各 area 的集成/评审入口；任务分支从其切出，合并后自动删除 |
| `feat/I-xx-<slug>`、`fix/I-xx-<slug>`、`docs/I-xx-<slug>`、`test/I-xx-<slug>` | 临时任务分支（一 Issue 一分支） | 所属 `feature/<area>` | PR 合回所属模块分支或 `develop` | PR 描述关联 Issue；合并后删除头分支 |

提交信息约定：`<type>(<area>): <动作> (I-xx)`，例：`feat(task): 批次派发幂等 (I-31)`、`docs(infra): 更新环境自查 (I-00)`。

### 8.2 推送与保护规则（已设置）

| 分支 | 规则 | 实现 |
| --- | --- | --- |
| `main` | 禁止直接 push，必须 PR；需 **1 个 approving review**；过期 review 自动失效；需解决对话；禁止强推、禁止删除；`enforce_admins=false`（owner 紧急可绕过，日常不得使用） | Classic branch protection + Repository ruleset |
| `develop` | 禁止直接 push，必须 PR；需 **1 个 approving review**；过期 review 自动失效；需解决对话；禁止强推、禁止删除；`enforce_admins=false`（owner 仅应急通道） | Classic branch protection + Repository ruleset |
| `main` / `develop`（叠加） | Repository ruleset「main/develop 分支保护（PR 评审 + 禁强推/删）」：deletion、non_fast_forward、pull_request（1 approval / dismiss stale / thread resolution）；RepositoryRole admin（actor_id 5）bypass_mode=always；`enforcement=active`，include `refs/heads/main`、`refs/heads/develop` | Repository ruleset（id 29889398，CN-027） |
| `feature/*` | 禁止删除引用、禁止非快进 push；`enforcement=active`，包含 `refs/heads/feature/*` | Repository ruleset「feature 分区分支保护」 |

- 仓库设置：`delete_branch_on_merge=true`（PR 合并后自动删除头分支）；
- **`required_status_checks`**：已通过 repository ruleset `29889398` 启用 `CI · Maven test (H2)`（integration_id 15368，CN-041），并自 CN-043 起增加 `CI · Format & structure`、`CI · Content & API contract`、`CI · Frontend snapshot & build`；classic branch protection 不重复配置，以 ruleset 为准；
- **绕过规则**：仅 owner（YigariKalpas，仓库 admin）作为应急通道：classic protection 为 `enforce_admins=false`，ruleset 的 bypass_actors 为 RepositoryRole admin（actor_id 5，bypass_mode=always）；事后必须在 Issue/CN 中补记；普通 collaborator（写权限）对 `main`/`develop` 的直推会被 GitHub 拒绝。任务分支（`feat/I-xx-…` 等）可自由 push，合并后自动删除。
- **规则叠加**：`main`/`develop` 同时受 classic branch protection 与 repository ruleset「main/develop 分支保护（PR 评审 + 禁强推/删）」约束；`feature/*` 由「feature 分区分支保护」ruleset 约束；`delete_branch_on_merge=true`。
- 推荐 PR 流程：`feature/<area>` 切 `feat/I-xx-…` → 开发并 `scripts/mvn.ps1 test` → PR（模板 `.github/PULL_REQUEST_TEMPLATE.md`：关联 Issue、改动、验证方式、DoD 检查）→ 合入 `feature/<area>` 或 `develop` → 里程碑时 `develop` → PR → `main`（1 人评审）。PR 必填要素见 `15 §2.3`，模板已同步 `.github/PULL_REQUEST_TEMPLATE.md`。

### 8.3 标签（18 个，已创建）

- `area:*`（8）：`area:infra` `area:user` `area:station` `area:task` `area:billing` `area:front` `area:qa` `area:docs`
- `type:*`（5）：`type:feat` `type:test` `type:docs` `type:chore` `type:bug`
- `prio:*`（4）：`prio:critical`（**最高，P0 之上：启动/口径冻结/阻断级**）、`prio:P0`、`prio:P1`、`prio:P2`
- `blocked`（1）

### 8.4 里程碑（5 个，已创建）

| # | 里程碑 | 周（新） | 标志 | open/closed |
| --- | --- | --- | --- | --- |
| 1 | M4 骨架可运行 | W1（12-15 ~ 12-20） | 应用可启动，登录 + 入库最小闭环 | 8 / 2 |
| 2 | M5 主链路贯通 | W2–W3 初（12-21 ~ 12-30） | 发布→批次→确认→核销→送达 走通 | 22 / 0 |
| 3 | M6 计酬与仓配完成 | W3（12-28 ~ 01-03） | 有效日/月结 + 仓配全量 + B-02 | 10 / 0 |
| 4 | M7 测试通过 | W4 前半（01-04 ~ 01-06） | 43 条 TC 通过率 ≥90%，无 S1/S2 | 5 / 0 |
| 5 | M8 验收交付 | 01-07 ~ 01-08 | 演示通过、文档/代码冻结、答辩材料齐 | 1 / 0 |

> 计数口径：按 GitHub 实际里程碑归属（CN-027 后）：M4 8 open / 2 closed；M5 22 / 0；M6 10 / 0；M7 5 / 0；M8 1 / 0；合计 48 条。

### 8.5 工程化 Issue（48 条：40 初始 + 3 启动 + 5 文档/过程控制；已按账号发派）

- 按 `issues.csv` 逐行创建：标题 `[area] 动作：对象`；标签取 `area:* / type:* / prio:*`；里程碑按 M4–M8；正文含「Issue 编号 · 主责 · 预估 · 截止 · 依赖 / 验收标准 / 协作约定 / 关联文档」；
- **2026-12-15 调整（CN-018）**：团队改为 **4 人（A/B/C/D）**、截止改为 **W1–W4（DDL 2027-01-08）**；GitHub 上 40 条 Issue 的正文首行（主责/截止）与 5 个里程碑描述已同步；
- **2026-12-18（CN-020）**：新增 `I-06`/`I-07`/`I-08`（启动/接口口径冻结/写作口径冻结，A，W1 12-18~12-19）= `#41`/`#42`/`#43`；
- **2026-12-18 回退强制分配并强化文档任务（CN-022）**：清除全部 Issue 的 assignee，改为**不强制 assign**（Issue 以主责代号 A/B/C/D 标注，成员认领后自行在 GitHub assign 自己；账号由团队自行对应，不在文档硬编码）；新增 `I-63`~`I-67`（文档校验/评审与缺陷模板/度量脚本/Gate 与 SQA/接口-文档一致性，A，W2–W3）= `#44`~`#48`，同样不 assign；
- **I-00（#1）已关闭**并附完成说明（commit `096e62b`）；
- **2026-12-18 状态切换与优先级（CN-023）**：`I-06`(#41)/`I-07`(#42)/`I-08`(#43) 由 open → **closed** 并附完成评论（启动基线/口径冻结提前生效）；三者标签 `prio:P0` → **`prio:critical`**（新增标签，P0 之上）；`I-05`(#6)/`I-63`(#44)/`I-65`(#46)/`I-67`(#48) 由 `prio:P1` → **`prio:P0`**；
- **2026-12-18 账号发派与启动模块 DDL 细化（CN-026）**：账号映射 **A=YigariKalpas、B=Rayrayrayray35、C=Booooyy、D=zzih1205**；assign 成功 36 条（A 19 / C 9 / D 8），**B 12 条待 Rayrayrayray35 接受邀请后补**；启动模块 DDL：I-02→2026-12-18、I-01/I-03/I-05/I-20→2026-12-19、I-10→2026-12-20、I-63/I-64/I-66/I-67→2026-12-23、I-65→2026-12-29；**统一基本口径冻结 DDL：2026-12-18 24:00 生效**（#41/#42/#43 公告，@ 到个人）；
- **2026-12-18 分支规则与 Issue 状态（CN-027）**：`main`/`develop` 新增 repository ruleset「main/develop 分支保护（PR 评审 + 禁强推/删）」（id 29889398：deletion、non_fast_forward、pull_request 1 approval / dismiss stale / thread resolution；RepositoryRole admin bypass_mode=always），与 classic branch protection 叠加生效；`I-07`(#42)/`I-08`(#43) 由 closed → **open**（重新打开，待 12-18 24:00 冻结生效后关闭；正文日期由 12-19 更正为 12-18）；`I-06`(#41) 保持 closed；"不强制 assign"表述作废（以 §2.5 发派为准）；
- **共 2 条已关闭（I-00、I-06）/ 46 条 open**（I-07/I-08 冻结后关单）；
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
| I-06 | #41 | I-07 | #42 | I-08 | #43 | — | — |
| I-63 | #44 | I-64 | #45 | I-65 | #46 | I-66 | #47 |
| I-67 | #48 | — | — | — | — | — | — |

> 每周 Review 看板：`prio:P0` 未完成 → 进站会；`blocked` 必须写明被谁阻塞（依赖 Issue 已完成则去掉该标签）。

---

## 9 下一步（12-18 起，W1 收尾 → W2）

1. **已完成（12-18）**：`I-06`（启动会/协作基线/看板）**已关闭**（GitHub #41，priority `prio:critical`）；`I-07`/`I-08` 于 CN-027 **重新打开（#42/#43，open）**，待 **2026-12-18 24:00** 统一基本口径冻结生效后关闭；**后续接口/字段/错误码/写作口径变更一律走 CN 单**（A 批准 + 影响 owner 确认，仅向后兼容新增）；
2. **账号与发派（2026-12-18）**：A=YigariKalpas、B=Rayrayrayray35、C=Booooyy、D=zzih1205；已 assign 48 条（A 19/B 12/C 9/D 8；B 已于 12-19 接受邀请并由 A 补 assign）；启动模块 DDL：I-02 12-18（今天）、I-01/I-03/I-05/I-20 12-19、I-10 12-20、I-63/I-64/I-66/I-67 12-23、I-65 12-29；**统一基本口径冻结 DDL 2026-12-18 24:00**（20:00 前在 #42/#43 确认；之后变更走 CN 单）；
3. **W1 剩余（12-18~12-20）**：A 于 20:00 前确认 I-07/I-08（24:00 冻结后关闭）并关 I-01/I-02/I-03/I-05（I-05 已提 P0，CI workflow）；B 完成 I-20；C 待 I-02 后开 I-10；D 接受协作者邀请、建前端工程壳、做 TC↔测试映射；
4. **12-20（W1 末，M4）**：演示「登录（I-10）→ 入库 + 推荐库位（I-20）」，确认 I-01/I-03/I-05 已合入；Gate 评审 REV-M4 + SQA-M4；首次手工跑文档校验；
5. **W2（12-21~12-27）文档强化与过程控制**：A 完成 I-63（check-docs 脚本，P0）、I-64（评审/缺陷/周报模板）、I-66（Gate 与 SQA 审计检查单）、I-67（接口-文档一致性脚本，P0）；W3 完成 I-65（度量脚本，P0）——模板与 Gate 见 `docs/12-过程管理与质量控制.md`；
6. **W2 起**：按 `06 §4` 的 A/B/C/D 清单推进（每 Issue 截止见 `issues.csv` 的 due）；**最终 DDL 2027-01-08 24:00**；启动待办清单见 `13-启动待办清单.md`（2026-12-18 快照）；飞书文案见 `11-飞书启动说明简稿.md`（当前版）。
