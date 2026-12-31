package com.didian.billing;

import org.apache.ibatis.executor.Executor;
import org.apache.ibatis.mapping.MappedStatement;
import org.apache.ibatis.plugin.*;
import org.apache.ibatis.reflection.ReflectionException;
import org.apache.ibatis.reflection.SystemMetaObject;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.dao.PermissionDeniedDataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;
import java.util.concurrent.*;
import java.util.function.Consumer;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.NONE)
@ActiveProfiles("h2")
class WorkdayBatchIntegrationTest {
    private static final LocalDate DAY = LocalDate.of(2027, 1, 3);
    private static final long A = 41101L, B = 41102L, C = 41103L;
    private static final List<Long> ALL = List.of(A, B, C);

    @Autowired private JdbcTemplate jdbc;
    @Autowired private WorkdayBatchService batch;
    @Autowired private WorkdayService single;
    @Autowired private PlatformTransactionManager manager;
    @Autowired private InsertProbe probe;

    // 真实 INSERT 完成后再注入异常，避免把未执行写入误判为事务回滚。
    @TestConfiguration
    static class ProbeConfig {
        @Bean InsertProbe insertProbe() { return new InsertProbe(); }
    }

    @Intercepts(@Signature(type = Executor.class, method = "update",
            args = {MappedStatement.class, Object.class}))
    static class InsertProbe implements Interceptor {
        String failureState;
        Consumer<Workday> afterInsert;
        volatile CyclicBarrier concurrentInsert;

        @Override
        public Object intercept(Invocation invocation) throws Throwable {
            if (!(invocation.getArgs()[1] instanceof Workday row) || !DAY.equals(row.day)) {
                return invocation.proceed();
            }
            if (concurrentInsert != null) concurrentInsert.await(10, TimeUnit.SECONDS);
            Object result = invocation.proceed();
            if (row.riderId == B && afterInsert != null) {
                assertEquals(1, result);
                afterInsert.accept(row);
            }
            if (row.riderId == B && failureState != null) {
                assertEquals(1, result);
                throw new SQLException("I41 after insert", failureState);
            }
            return result;
        }
    }

    // 每位骑手独立提交，测试本身不包外层回滚事务，显式清理专用数据。
    @AfterEach
    void cleanup() {
        probe.failureState = null;
        probe.afterInsert = null;
        probe.concurrentInsert = null;
        jdbc.update("delete from workday where rider_id between ? and ? and day=?", A, C, DAY);
        jdbc.update("delete from task_order where parcel_id between 411001 and 411099");
        jdbc.update("delete from parcel where id between 411001 and 411099");
    }

    private int parcelId = 411000;

    private void deliver(long rider, int count, String kg) {
        for (int i = 0; i < count; i++) {
            int id = ++parcelId;
            jdbc.update("""
                    insert into parcel(id,waybill_no,station_id,receiver_tail,size_tier,weight_kg)
                    values (?, ?, 1, '1234', 'M', ?)
                    """, id, "I41-batch-" + id, new BigDecimal(kg));
            jdbc.update("""
                    insert into task_order(student_id,rider_id,station_id,parcel_id,building,room,
                                           size_tier,price,status,delivered_at)
                    values (1, ?, 1, ?, 'A', '101', 'M', 3, 'DELIVERED', ?)
                    """, rider, id, DAY.atTime(12, 0));
        }
    }

    private void assertRows(long rider, int expected) {
        assertEquals(expected, jdbc.queryForObject(
                "select count(*) from workday where rider_id=? and day=?", Integer.class, rider, DAY));
    }

    private void valid(long rider, int count, String kg) {
        assertRows(rider, 1);
        assertEquals(1, jdbc.queryForObject("""
                select count(*) from workday where rider_id=? and day=? and status='VALID'
                and task_count=? and total_weight_kg=?
                """, Integer.class, rider, DAY, count, new BigDecimal(kg)));
    }

    @Test
    void ridersQualifyByDifferentThresholds() {
        deliver(A, 8, "2.5");
        deliver(B, 10, "0.5");
        assertTrue(batch.judgeBatch(List.of(A, B), DAY).isEmpty());
        valid(A, 8, "20");
        valid(B, 10, "5");
    }

    @Test
    void totalsAreNeverPooledAndUnqualifiedRidersAreNotFailures() {
        deliver(A, 5, "2.5");
        deliver(B, 5, "2.5");
        deliver(C, 10, "2");
        assertTrue(batch.judgeBatch(ALL, DAY).isEmpty());
        assertRows(A, 0);
        assertRows(B, 0);
        valid(C, 10, "20");
    }

    @Test
    void repeatedBatchAndOverlappingBatchesAreIdempotent() {
        for (long id : ALL) deliver(id, 10, "1");
        var first = List.of(A, B, A);
        assertTrue(batch.judgeBatch(first, DAY).isEmpty());
        assertTrue(batch.judgeBatch(first, DAY).isEmpty());
        assertRows(C, 0);
        assertTrue(batch.judgeBatch(List.of(B, C), DAY).isEmpty());
        for (long id : ALL) valid(id, 10, "10");
    }

    @Test
    void existingSingleJudgmentKeepsOriginalRow() {
        deliver(A, 10, "1");
        assertTrue(single.judge(A, DAY));
        String sql = "select id from workday where rider_id=? and day=?";
        Long original = jdbc.queryForObject(sql, Long.class, A, DAY);
        assertTrue(batch.judgeBatch(ALL, DAY).isEmpty());
        valid(A, 10, "10");
        assertEquals(original, jdbc.queryForObject(sql, Long.class, A, DAY));
    }

    @Test
    void failedInsertRollsBackOnlyBAndAllowsTargetedRetry() {
        for (long id : ALL) deliver(id, 10, "1");
        probe.failureState = "23000";
        var failures = batch.judgeBatch(ALL, DAY);
        assertEquals(1, failures.size());
        assertEquals(B, failures.get(0).riderId());
        assertTrue(failures.get(0).reason().contains("I41 after insert"));
        valid(A, 10, "10");
        assertRows(B, 0);
        valid(C, 10, "10");
        probe.failureState = null;
        assertTrue(batch.judgeBatch(List.of(B), DAY).isEmpty());
        for (long id : ALL) valid(id, 10, "10");
    }

    @Test
    void connectionFailureStopsBeforeCAndKeepsA() {
        for (long id : ALL) deliver(id, 10, "1");
        probe.failureState = "08006";
        RuntimeException error = assertThrows(RuntimeException.class, () -> batch.judgeBatch(ALL, DAY));
        assertTrue(error.getMessage().contains("I41 after insert"));
        valid(A, 10, "10");
        assertRows(B, 0);
        assertRows(C, 0);
    }

    @Test
    void missingMapperPropertyStopsBeforeCAndKeepsA() {
        probe.afterInsert = row -> SystemMetaObject.forObject(row).getValue("w");
        assertBatchStopsAtB(ReflectionException.class);
    }

    @Test
    void permissionDeniedStopsBeforeCAndKeepsA() {
        probe.afterInsert = row -> {
            throw new PermissionDeniedDataAccessException("workday INSERT denied", null);
        };
        assertBatchStopsAtB(PermissionDeniedDataAccessException.class);
    }

    @Test
    void rawDatabasePrivilegeFailureStopsBeforeCAndKeepsA() {
        probe.failureState = "42501";
        assertBatchStopsAtB(SQLException.class);
    }

    private void assertBatchStopsAtB(Class<? extends Throwable> expected) {
        for (long id : ALL) deliver(id, 10, "1");
        Throwable error = assertThrows(RuntimeException.class, () -> batch.judgeBatch(ALL, DAY));
        while (error != null && !expected.isInstance(error)) error = error.getCause();
        assertNotNull(error, expected.getName());
        valid(A, 10, "10");
        assertRows(B, 0);
        assertRows(C, 0);
    }

    @Test
    void outerRollbackDoesNotUndoSuccessfulRider() {
        deliver(A, 8, "2.5");
        new TransactionTemplate(manager).executeWithoutResult(tx -> {
            assertTrue(batch.judgeBatch(List.of(A), DAY).isEmpty());
            tx.setRollbackOnly();
        });
        valid(A, 8, "20");
    }

    @Test
    void concurrentBatchesInsertOnlyOnce() throws Exception {
        deliver(A, 8, "2.5");
        probe.concurrentInsert = new CyclicBarrier(2);
        ExecutorService pool = Executors.newFixedThreadPool(2);
        try {
            Callable<List<WorkdayBatchService.Failure>> run = () -> batch.judgeBatch(List.of(A), DAY);
            var first = pool.submit(run);
            var second = pool.submit(run);
            assertTrue(first.get(20, TimeUnit.SECONDS).isEmpty());
            assertTrue(second.get(20, TimeUnit.SECONDS).isEmpty());
            valid(A, 8, "20");
        } finally {
            pool.shutdownNow();
            assertTrue(pool.awaitTermination(10, TimeUnit.SECONDS));
        }
    }
}
