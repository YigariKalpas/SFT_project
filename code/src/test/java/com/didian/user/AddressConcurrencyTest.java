package com.didian.user;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.List;
import java.util.concurrent.*;
import java.util.function.Supplier;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("h2")
class AddressConcurrencyTest {
    private static final long A = 11201, B = 11202;
    @Autowired AddressService service;
    @Autowired JdbcTemplate db;
    @Autowired PlatformTransactionManager manager;

    @BeforeEach
    void setup() {
        db.update("insert into user(id,username,password_hash,role) values "
                + "(?,'concurrent_a','test-a','STUDENT'),(?,'concurrent_b','test-b','STUDENT')", A, B);
    }

    @AfterEach
    void cleanup() {
        db.update("delete from address where user_id in (?,?)", A, B);
        db.update("delete from user where id in (?,?)", A, B);
    }

    private AddressDTO address(String building, boolean primary) {
        AddressDTO dto = new AddressDTO();
        dto.building = building;
        dto.room = "305";
        dto.isDefault = primary;
        return dto;
    }

    private void check(long owner, int count, List<Long> candidates) {
        assertEquals(count, db.queryForObject("select count(*) from address where user_id=?",
                Integer.class, owner));
        List<Long> defaults = db.queryForList("select id from address where user_id=? and is_default=1",
                Long.class, owner);
        assertEquals(1, defaults.size(), "同一用户只能保留一个默认地址");
        assertTrue(candidates.contains(defaults.get(0)));
    }

    @Test
    void simultaneousFirstDefaultsLeaveBothAddressesButOnlyOneDefault() throws Exception {
        long other = service.add(B, address("10栋", true));
        // 保持首笔写入未提交，确保第二个事务在第一笔完成前进入数据库。
        ExecutorService worker = Executors.newSingleThreadExecutor();
        try {
            record Inserts(long first, Future<Long> second) {}
            Inserts inserts = new TransactionTemplate(manager).execute(tx -> {
                long first = service.add(A, address("11栋", true));
                int firstSession = db.queryForObject("select session_id()", Integer.class);
                Future<Long> next = worker.submit(() -> service.add(A, address("12栋", true)));
                long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(5);
                while (!next.isDone() && db.queryForObject(
                        "select count(*) from information_schema.sessions where blocker_id=?",
                        Integer.class, firstSession) == 0) {
                    if (System.nanoTime() > deadline) fail("第二个事务未进入预期的并发窗口");
                    java.util.concurrent.locks.LockSupport.parkNanos(TimeUnit.MILLISECONDS.toNanos(10));
                }
                return new Inserts(first, next);
            });
            assertNotNull(inserts);
            long second = inserts.second().get(10, TimeUnit.SECONDS);
            assertNotEquals(inserts.first(), second);
            check(A, 2, List.of(inserts.first(), second));
            check(B, 1, List.of(other));
        } finally {
            worker.shutdownNow();
            assertTrue(worker.awaitTermination(10, TimeUnit.SECONDS));
        }
    }

    private void race(Supplier<Boolean> left, Supplier<Boolean> right) throws Exception {
        CyclicBarrier start = new CyclicBarrier(2);
        ExecutorService pool = Executors.newFixedThreadPool(2);
        try {
            Future<Boolean> first = pool.submit(() -> {
                start.await(5, TimeUnit.SECONDS);
                return left.get();
            });
            Future<Boolean> second = pool.submit(() -> {
                start.await(5, TimeUnit.SECONDS);
                return right.get();
            });
            assertTrue(first.get(10, TimeUnit.SECONDS));
            assertTrue(second.get(10, TimeUnit.SECONDS));
        } finally {
            pool.shutdownNow();
            assertTrue(pool.awaitTermination(10, TimeUnit.SECONDS));
        }
    }

    @Test
    void competingEditsReplaceTheOldDefault() throws Exception {
        service.add(A, address("10栋", true));
        long x = service.add(A, address("11栋", false));
        long y = service.add(A, address("12栋", false));
        race(() -> service.update(A, x, address("11栋", true)),
                () -> service.update(A, y, address("12栋", true)));
        check(A, 3, List.of(x, y));
    }

    @Test
    void addingAndPromotingAnAddressCompeteForOneDefault() throws Exception {
        long old = service.add(A, address("10栋", true));
        long target = service.add(A, address("11栋", false));
        race(() -> service.add(A, address("12栋", true)) != null,
                () -> service.update(A, target, address("11栋", true)));
        long added = db.queryForObject("select id from address where user_id=? and id not in (?,?)",
                Long.class, A, old, target);
        check(A, 3, List.of(target, added));
    }

    @Test
    void differentOwnersKeepIndependentDefaults() throws Exception {
        long x = service.add(A, address("11栋", true));
        long y = service.add(B, address("12栋", true));
        race(() -> service.add(A, address("13栋", true)) != null,
                () -> service.add(B, address("14栋", true)) != null);
        for (long owner : List.of(A, B)) {
            List<Long> added = db.queryForList("select id from address where user_id=? and id not in (?,?)",
                    Long.class, owner, x, y);
            check(owner, 2, added);
        }
    }
}
