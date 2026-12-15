package com.didian;

import com.didian.user.RiderMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * I-00 环境冒烟测试：验证 H2 建表脚本（14 张表）、种子数据与 Spring 上下文可用。
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.NONE)
class EnvSmokeTest {

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private RiderMapper riderMapper;

    @Test
    void riderAvailableTodayWorks() {
        assertEquals(1, riderMapper.availableToday(1L).size(), "H2 下可查到今日排班的 ACTIVE 骑手");
    }

    @Test
    void schemaCreatesFourteenTables() {
        Integer tables = jdbc.queryForObject(
                "select count(*) from information_schema.tables where table_schema = 'public'", Integer.class);
        assertEquals(14, tables, "应建出 14 张表");
    }

    @Test
    void seedDataLoaded() {
        assertEquals(2, count("station"));
        assertEquals(6, count("user"));
        assertEquals(5, count("parcel"));
        assertEquals(5, count("pricing_rule"));
        assertEquals(2, count("task_order"));
        assertEquals(1, count("rider_profile"));
        assertEquals(1, jdbc.queryForObject(
                "select count(*) from rider_profile where status = 'ACTIVE'", Integer.class));
    }

    @Test
    void workdayRulesSeededWithUniqueKey() {
        assertTrue(jdbc.queryForObject(
                "select count(*) from information_schema.table_constraints "
                        + "where table_schema = 'public' and constraint_type = 'UNIQUE'", Integer.class) >= 5,
                "至少 5 个唯一约束（槽位/运单/批次/工作日/结算）");
    }

    private int count(String table) {
        Integer n = jdbc.queryForObject("select count(*) from \"" + table + "\"", Integer.class);
        return n == null ? 0 : n;
    }
}
