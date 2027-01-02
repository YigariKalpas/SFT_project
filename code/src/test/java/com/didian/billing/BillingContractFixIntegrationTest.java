package com.didian.billing;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * 回归测试：C 在 PR #56 反馈的两处前后端不一致。
 * 1) /api/rider/workdays 在 H2（以及 MySQL）下按月查询，不依赖 MySQL 专用 DATE_FORMAT；
 * 2) /api/settlement/{month} 与 /api/settlement/mine 返回结算单 id，供 /settlement/{id}/confirm 使用。
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("h2")
class BillingContractFixIntegrationTest {
    private static final long RIDER = 43001L, USER = 53001L;
    private static final String MONTH = "2028-02";

    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate jdbc;

    @BeforeEach
    void setUp() {
        jdbc.update("insert into rider_profile(id,user_id,student_no,status) values(?,?,?,'ACTIVE')",
                RIDER, USER, "A43001");
    }

    @AfterEach
    void cleanUp() {
        jdbc.update("delete from status_flow where biz_type='SETTLEMENT' and biz_id in "
                + "(select id from settlement where rider_id=?)", RIDER);
        jdbc.update("delete from settlement where rider_id=?", RIDER);
        jdbc.update("delete from workday where rider_id=?", RIDER);
        jdbc.update("delete from rider_profile where id=?", RIDER);
    }

    private void workday(LocalDate day, String kg, int count, String status) {
        jdbc.update("insert into workday(rider_id,day,total_weight_kg,task_count,status) values(?,?,?,?,?)",
                RIDER, day, new java.math.BigDecimal(kg), count, status);
    }

    @Test
    void workdaysMonthQueriesInclusiveCalendarRangeOnH2() throws Exception {
        workday(LocalDate.of(2028, 1, 31), "20", 8, "VALID");
        workday(LocalDate.of(2028, 2, 1), "21.5", 9, "VALID");
        workday(LocalDate.of(2028, 2, 15), "22", 10, "VALID");
        workday(LocalDate.of(2028, 2, 29), "23", 11, "VALID");
        workday(LocalDate.of(2028, 3, 1), "20", 8, "VALID");
        workday(LocalDate.of(2028, 2, 10), "19", 9, "INVALID");

        mvc.perform(get("/api/rider/workdays")
                        .param("riderId", Long.toString(RIDER))
                        .param("month", MONTH))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(1))
                .andExpect(jsonPath("$.data.month").value(MONTH))
                .andExpect(jsonPath("$.data.validDays").value(4))
                .andExpect(jsonPath("$.data.capped").value(false))
                .andExpect(jsonPath("$.data.days.length()").value(4))
                .andExpect(jsonPath("$.data.days[0].day").value("2028-02-01"))
                .andExpect(jsonPath("$.data.days[0].totalWeightKg").value(21.5))
                .andExpect(jsonPath("$.data.days[0].taskCount").value(9))
                .andExpect(jsonPath("$.data.days[3].day").value("2028-02-29"));
    }

    @Test
    void workdaysMonthCapsValidDaysAtFifteen() throws Exception {
        for (int i = 1; i <= 16; i++) {
            workday(LocalDate.of(2029, 1, i), "20", 8, "VALID");
        }
        mvc.perform(get("/api/rider/workdays")
                        .param("riderId", Long.toString(RIDER))
                        .param("month", "2029-01"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.validDays").value(15))
                .andExpect(jsonPath("$.data.capped").value(true))
                .andExpect(jsonPath("$.data.days.length()").value(16));
    }

    @Test
    void workdaysMonthRejectsInvalidMonthWith1101() throws Exception {
        for (String month : new String[]{"2028-13", "2028-2", "0000-01", "2028-02-01", ""}) {
            mvc.perform(get("/api/rider/workdays")
                            .param("riderId", Long.toString(RIDER))
                            .param("month", month))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.code").value(1101));
        }
    }

    @Test
    void settlementMonthAndMineExposeIdUsableForConfirmation() throws Exception {
        workday(LocalDate.of(2028, 2, 1), "20", 8, "VALID");
        workday(LocalDate.of(2028, 2, 2), "20", 8, "VALID");

        mvc.perform(get("/api/settlement/" + MONTH).param("riderId", Long.toString(RIDER)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(1))
                .andExpect(jsonPath("$.data.id").isNumber())
                .andExpect(jsonPath("$.data.validDays").value(2))
                .andExpect(jsonPath("$.data.totalAmount").value(200.0));

        long id = jdbc.queryForObject("select id from settlement where rider_id=? and month=?",
                Long.class, RIDER, MONTH);

        mvc.perform(get("/api/settlement/mine").param("riderId", Long.toString(RIDER)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.total").value(1))
                .andExpect(jsonPath("$.data.list[0].id").value(id))
                .andExpect(jsonPath("$.data.list[0].month").value(MONTH));

        mvc.perform(post("/api/settlement/" + id + "/confirm").param("riderId", Long.toString(RIDER)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.id").value(id))
                .andExpect(jsonPath("$.data.status").value("SETTLED"));
    }
}
