package com.didian.task;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.NONE, properties = {
        "spring.datasource.url=jdbc:h2:mem:i32_dispatch;MODE=MySQL;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1;NON_KEYWORDS=USER,DAY,VALUE,KEY,YEAR,MONTH,TYPE,ROW"
})
@ActiveProfiles("h2")
@Transactional
class AllocationAlgorithmIntegrationTest {
    private static final long R1 = 81001L, R2 = 81002L, R3 = 81003L;
    @Autowired DispatchService dispatch;
    @Autowired TaskMapper tasks;
    @Autowired JdbcTemplate jdbc;

    private long nextParcel = 85000L, nextTask = 86000L;

    private void base() {
        // 隔离种子骑手/任务，测试只使用本用例创建的骑手与任务。
        jdbc.update("delete from shift where rider_id=1");
        jdbc.update("update task_order set status='CANCELED' where status='PENDING'");
    }

    private void rider(long riderId, long userId, String username) {
        jdbc.update("insert into user(id,username,password_hash,role,station_id) values(?,?,'x','RIDER',1)",
                userId, username);
        jdbc.update("insert into rider_profile(id,user_id,student_no,status) values(?,?,?,'ACTIVE')",
                riderId, userId, "I32-" + riderId);
        jdbc.update("insert into shift(rider_id,day,start_time,end_time) values(?,curdate(),'08:00:00','20:00:00')",
                riderId);
    }

    private long doneTask(long riderId, LocalDateTime dispatchedAt) {
        long parcel = ++nextParcel, task = ++nextTask;
        jdbc.update("insert into parcel(id,waybill_no,station_id,receiver_tail,size_tier,weight_kg) "
                + "values(?,?,1,'0001','M',1)", parcel, "I32-" + parcel);
        jdbc.update("insert into task_order(id,student_id,rider_id,station_id,parcel_id,building,room,size_tier,price,"
                        + "status,dispatched_at,created_at) values(?,4,?,1,?,'历史楼','101','M',5,'DONE',?,?)",
                task, riderId, parcel, dispatchedAt, dispatchedAt);
        return task;
    }

    private long pendingTask(LocalDateTime createdAt, String sizeTier, String building) {
        long parcel = ++nextParcel, task = ++nextTask;
        jdbc.update("insert into parcel(id,waybill_no,station_id,receiver_tail,size_tier,weight_kg) "
                + "values(?,?,1,'0001',?,1)", parcel, "I32-" + parcel, sizeTier);
        jdbc.update("insert into task_order(id,student_id,station_id,parcel_id,building,room,size_tier,price,"
                        + "status,created_at) values(?,4,1,?,?,'101',?,5,'PENDING',?)",
                task, parcel, building, sizeTier, createdAt);
        return task;
    }

    private long riderOf(long taskId) {
        return jdbc.queryForObject("select rider_id from task_order where id=?", Long.class, taskId);
    }

    @Test
    void fairnessOrderUsesCapacityThenLastDispatchThenTodayCount() {
        base();
        rider(R1, 91001L, "i32r1");
        rider(R2, 91002L, "i32r2");
        rider(R3, 91003L, "i32r3");
        LocalDateTime now = LocalDateTime.now().withNano(0);
        doneTask(R1, now.minusDays(1)); // 上次派发最久，今日单量 0
        doneTask(R2, now); doneTask(R2, now); // 上次派发=now，今日单量 2
        doneTask(R3, now); // 上次派发=now，今日单量 1

        long t1 = pendingTask(now.minusMinutes(3), "M", "1号楼");
        long t2 = pendingTask(now.minusMinutes(2), "M", "2号楼");
        long t3 = pendingTask(now.minusMinutes(1), "M", "3号楼");
        Batch batch = dispatch.run(1L, LocalDateTime.of(2027, 1, 1, 12, 0));

        assertEquals(3, batch.taskCount);
        assertEquals(6, batch.capacityScore);
        assertEquals(R1, riderOf(t1), "剩余容量相同时应优先上次派发最久的骑手");
        assertEquals(R3, riderOf(t2), "上次派发相同应优先今日单量更少的骑手");
        assertEquals(R2, riderOf(t3), "前两单后应轮到剩余容量更多的 R2");
        assertEquals(2, tasks.inTransitScore(R1));
        assertEquals(2, tasks.inTransitScore(R2));
        assertEquals(2, tasks.inTransitScore(R3));
    }

    @Test
    void buildingClusterKeepsSameTypeAndBuildingTogether() {
        base();
        rider(R1, 91001L, "i32r1");
        rider(R2, 91002L, "i32r2");
        LocalDateTime now = LocalDateTime.now().withNano(0);
        long t1 = pendingTask(now.minusMinutes(3), "M", "3号楼");
        long t2 = pendingTask(now.minusMinutes(2), "M", "3号楼");
        long t3 = pendingTask(now.minusMinutes(1), "M", "5号楼");

        Batch batch = dispatch.run(1L, LocalDateTime.of(2027, 1, 1, 12, 15));

        assertEquals(3, batch.taskCount);
        assertEquals(R1, riderOf(t1));
        assertEquals(R1, riderOf(t2), "同件型同楼栋应优先沿用同一骑手");
        assertEquals(R2, riderOf(t3), "不同楼栋任务应分配给剩余容量更多的另一骑手");
    }

    @Test
    void capacityNeverExceedsSixAndOverflowStaysPending() {
        base();
        rider(R1, 91001L, "i32r1");
        rider(R2, 91002L, "i32r2");
        LocalDateTime now = LocalDateTime.now().withNano(0);
        long t1 = pendingTask(now.minusMinutes(3), "L", "1号楼");
        long t2 = pendingTask(now.minusMinutes(2), "L", "2号楼");
        long t3 = pendingTask(now.minusMinutes(1), "L", "3号楼");

        Batch batch = dispatch.run(1L, LocalDateTime.of(2027, 1, 1, 12, 30));

        assertEquals(2, batch.taskCount);
        assertEquals(8, batch.capacityScore);
        assertEquals(4, tasks.inTransitScore(R1));
        assertEquals(4, tasks.inTransitScore(R2));
        assertEquals(1, jdbc.queryForObject(
                "select count(*) from task_order where id in (?,?,?) and status='PENDING'", Integer.class,
                t1, t2, t3));
        assertEquals("PENDING", jdbc.queryForObject(
                "select status from task_order where id=?", String.class, t3));
    }
}
