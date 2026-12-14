# 递点 · 代码骨架

- 技术栈：Spring Boot 3.3 / JDK 17 / MyBatis / MySQL 8
- 结构：common / user / task / station / billing 五个包，与 04 §2 的包结构一致
- 运行：改 application.yml 的数据库连接 → 执行 \`schema.sql\` → \`mvn spring-boot:run\`
- 测试：\`mvn test\`（WorkdayServiceTest / DispatchServiceTest 为边界与幂等示例）
- 数据口径：只做 M/L/F 件；送到楼下；五档价 3/5/6/8/10；有效日 ≥20kg 或 ≥10 件；日薪 100 元、月上限 15 天
