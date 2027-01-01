package com.didian.billing;

import com.didian.common.BizException;
import org.apache.ibatis.executor.Executor;
import org.apache.ibatis.mapping.MappedStatement;
import org.apache.ibatis.plugin.*;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.core.NestedExceptionUtils;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.concurrent.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("h2")
class SettlementIntegrationTest {
    private static final long A = 42001L, B = 42002L;
    private static final long A_USER = 52001L, B_USER = 52002L;
    private static final String MONTH = "2028-02";
    @Autowired SettlementService service;
    @Autowired JdbcTemplate jdbc;
    @Autowired MockMvc mvc;
    @Autowired WriteProbe probe;

    @TestConfiguration
    static class ProbeConfig {
        @Bean WriteProbe writeProbe() { return new WriteProbe(); }
    }

    // 只拦截本测试上下文中的结算写操作，保留真实 SQL 及事务边界。
    @Intercepts(@Signature(type = Executor.class, method = "update",
            args = {MappedStatement.class, Object.class}))
    static class WriteProbe implements Interceptor {
        volatile CyclicBarrier barrier;
        String failAfter;

        @Override
        public Object intercept(Invocation invocation) throws Throwable {
            String id = ((MappedStatement) invocation.getArgs()[0]).getId();
            String prefix = SettlementMapper.class.getName() + ".";
            if (barrier != null && id.equals(prefix + "insertIfAbsent")) {
                barrier.await(10, TimeUnit.SECONDS);
            }
            Object rows = invocation.proceed();
            if (failAfter != null && id.equals(prefix + failAfter)) {
                assertEquals(1, rows);
                throw new IllegalStateException("I42 after " + failAfter);
            }
            return rows;
        }
    }

    @BeforeEach
    void profiles() {
        jdbc.update("insert into rider_profile(id,user_id,student_no,status) values(?,?,?,'ACTIVE')",
                A, A_USER, "A42001");
        jdbc.update("insert into rider_profile(id,user_id,student_no,status) values(?,?,?,'ACTIVE')",
                B, B_USER, "B42002");
    }

    @AfterEach
    void cleanup() {
        probe.failAfter = null;
        probe.barrier = null;
        jdbc.update("delete from status_flow where biz_type='SETTLEMENT' and biz_id in "
                + "(select id from settlement where rider_id in (?,?))", A, B);
        jdbc.update("delete from settlement where rider_id in (?,?)", A, B);
        jdbc.update("delete from workday where rider_id in (?,?)", A, B);
        jdbc.update("delete from rider_profile where id in (?,?)", A, B);
    }

    private void day(long rider, LocalDate date, String status) {
        jdbc.update("insert into workday(rider_id,day,total_weight_kg,task_count,status) values(?,?,20,8,?)",
                rider, date, status);
    }

    private void days(int n) {
        for (int i = 1; i <= n; i++) day(A, LocalDate.of(2028, 2, i), "VALID");
    }

    private int rows() {
        return jdbc.queryForObject("select count(*) from settlement where rider_id=? and month=?",
                Integer.class, A, MONTH);
    }

    private int audits(long id) {
        return jdbc.queryForObject("select count(*) from status_flow where biz_type='SETTLEMENT' "
                + "and biz_id=? and from_status='PENDING_CONFIRM' and to_status='SETTLED' and operator=?",
                Integer.class, id, Long.toString(A_USER));
    }

    @ParameterizedTest
    @CsvSource({"0,0,0,false", "1,1,100,false", "10,10,1000,false", "12,12,1200,false",
            "15,15,1500,true", "16,15,1500,true"})
    void monthlyAmountAndCap(int count, int paid, int amount, boolean capped) {
        days(count);
        Settlement s = service.generate(A, MONTH);
        assertNotNull(s.id);
        assertEquals(A, s.riderId);
        assertEquals(MONTH, s.month);
        assertEquals(paid, s.validDays);
        assertEquals(0, BigDecimal.valueOf(100).compareTo(s.dailyRate));
        assertEquals(0, BigDecimal.valueOf(amount).compareTo(s.totalAmount));
        assertEquals(capped, s.capped);
        assertEquals("PENDING_CONFIRM", s.status);
        assertEquals(1, rows());
    }

    @Test
    void onlyValidDaysInRidersCalendarMonthIncludingLeapDay() {
        days(1);
        day(A, LocalDate.of(2028, 1, 31), "VALID");
        day(A, LocalDate.of(2028, 2, 2), "INVALID");
        day(A, LocalDate.of(2028, 2, 29), "VALID");
        day(A, LocalDate.of(2028, 3, 1), "VALID");
        day(B, LocalDate.of(2028, 2, 1), "VALID");
        assertEquals(2, service.generate(A, MONTH).validDays);
        assertEquals(1, service.generate(B, MONTH).validDays);
        assertEquals(1, service.generate(A, "2028-01").validDays);
        assertEquals(1, service.generate(A, "2028-03").validDays);
    }

    @Test
    void idempotentRetryAndExplicitDuplicate() {
        days(12);
        Settlement first = service.generateExplicitly(A, MONTH);
        assertEquals(first.id, service.generate(A, MONTH).id);
        assertEquals(4001, assertThrows(BizException.class,
                () -> service.generateExplicitly(A, MONTH)).code);
        assertEquals(1, rows());
    }

    @Test
    void concurrentGenerationReturnsSamePersistedRow() throws Exception {
        days(16);
        probe.barrier = new CyclicBarrier(2);
        ExecutorService pool = Executors.newFixedThreadPool(2);
        try {
            Callable<Settlement> generate = () -> service.generate(A, MONTH);
            Future<Settlement> first = pool.submit(generate);
            Future<Settlement> second = pool.submit(generate);
            Settlement one = first.get(20, TimeUnit.SECONDS);
            Settlement two = second.get(20, TimeUnit.SECONDS);
            assertNotNull(one.id);
            assertEquals(one.id, two.id);
            assertEquals(15, two.validDays);
            assertEquals(1, rows());
        } finally {
            pool.shutdownNow();
            assertTrue(pool.awaitTermination(10, TimeUnit.SECONDS));
        }
    }

    @Test
    void rollbackAfterInsertAndRetry() {
        days(1);
        probe.failAfter = "insertIfAbsent";
        RuntimeException failure = assertThrows(RuntimeException.class, () -> service.generate(A, MONTH));
        Throwable cause = NestedExceptionUtils.getMostSpecificCause(failure);
        assertInstanceOf(IllegalStateException.class, cause);
        assertEquals("I42 after insertIfAbsent", cause.getMessage());
        assertEquals(0, rows());
        probe.failAfter = null;
        assertNotNull(service.generate(A, MONTH).id);
    }

    @Test
    void confirmationAndAuditRollbackTogether() {
        days(1);
        long id = service.generate(A, MONTH).id;
        probe.failAfter = "auditConfirmation";
        RuntimeException failure = assertThrows(RuntimeException.class, () -> service.confirm(id, A));
        Throwable cause = NestedExceptionUtils.getMostSpecificCause(failure);
        assertInstanceOf(IllegalStateException.class, cause);
        assertEquals("I42 after auditConfirmation", cause.getMessage());
        assertEquals("PENDING_CONFIRM", service.getMonth(A, MONTH).status);
        assertEquals(0, audits(id));
        assertNull(jdbc.queryForObject("select settled_at from settlement where id=?", Object.class, id));
    }

    @Test
    void httpReadCreatesOnceAndOnlyOwnerCanConfirmOnce() throws Exception {
        days(12);
        String path = "/api/settlement/" + MONTH;
        for (int i = 0; i < 2; i++) {
            mvc.perform(get(path).param("riderId", Long.toString(A)))
                    .andExpect(status().isOk()).andExpect(jsonPath("$.code").value(1))
                    .andExpect(jsonPath("$.data.totalAmount").value(1200.0))
                    .andExpect(jsonPath("$.data.status").value("PENDING_CONFIRM"));
        }
        assertEquals(1, rows());
        long id = service.generate(A, MONTH).id;
        String confirm = "/api/settlement/" + id + "/confirm";
        mvc.perform(post(confirm).param("riderId", Long.toString(B)))
                .andExpect(status().isForbidden()).andExpect(jsonPath("$.code").value(1002));
        mvc.perform(post(confirm).param("riderId", Long.toString(A)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.status").value("SETTLED"));
        mvc.perform(post(confirm).param("riderId", Long.toString(A)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.code").value(2002));
        assertEquals("SETTLED", service.generate(A, MONTH).status);
        assertEquals(1, audits(id));
    }

    @ParameterizedTest
    @ValueSource(strings = {"DISPUTED", "SUSPENDED"})
    void blockedStatesArePreserved(String state) {
        long id = service.generate(A, MONTH).id;
        jdbc.update("update settlement set status=? where id=?", state, id);
        assertEquals(2002, assertThrows(BizException.class, () -> service.confirm(id, A)).code);
        assertEquals(state, service.generate(A, MONTH).status);
        assertEquals(0, audits(id));
    }

    @Test
    void zeroValidDayQueryCreatesZeroAmountStatement() throws Exception {
        mvc.perform(get("/api/settlement/" + MONTH).param("riderId", Long.toString(A)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.code").value(1))
                .andExpect(jsonPath("$.data.validDays").value(0))
                .andExpect(jsonPath("$.data.totalAmount").value(0.0))
                .andExpect(jsonPath("$.data.status").value("PENDING_CONFIRM"));
        assertEquals(1, rows());
    }

    @Test
    void changedDetailsBlockConfirmationWithoutOverwritingTheBill() {
        long id = service.generate(A, MONTH).id;
        days(1);
        assertEquals(2002, assertThrows(BizException.class, () -> service.confirm(id, A)).code);
        assertEquals(0, service.getMonth(A, MONTH).validDays);
        assertEquals(0, audits(id));
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"", "2028-2", "2028-00", "2028-13", "0000-01", "2028-02-01"})
    void invalidMonthDoesNotWrite(String month) {
        assertEquals(1101, assertThrows(BizException.class, () -> service.generate(A, month)).code);
        assertEquals(0, jdbc.queryForObject("select count(*) from settlement where rider_id=?", Integer.class, A));
    }

    @Test
    void invalidRiderAndBadHttpMonthAreRejected() throws Exception {
        assertEquals(1101, assertThrows(BizException.class, () -> service.getMonth(0, MONTH)).code);
        mvc.perform(get("/api/settlement/2028-13").param("riderId", Long.toString(A)))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value(1101));
    }
}
