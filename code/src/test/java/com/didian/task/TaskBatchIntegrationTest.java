package com.didian.task;

import com.didian.common.PageResult;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.NONE, properties = {
        "spring.datasource.url=jdbc:h2:mem:i31_batch;MODE=MySQL;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1;NON_KEYWORDS=USER,DAY,VALUE,KEY,YEAR,MONTH,TYPE,ROW"
})
@ActiveProfiles("h2")
@Transactional
class TaskBatchIntegrationTest {
    @Autowired DispatchService dispatch;
    @Autowired TaskMapper tasks;
    @Autowired JdbcTemplate jdbc;

    @Test
    void manualBatchIsIdempotentAndDispatchesSeedTasks() {
        LocalDateTime window = LocalDateTime.of(2027, 1, 1, 10, 0);
        Batch first = dispatch.run(1L, window);
        assertNotNull(first.id);
        assertEquals("DISPATCHED", first.status);
        assertEquals(2, first.taskCount);
        assertEquals(6, first.capacityScore);
        assertEquals(2, jdbc.queryForObject(
                "select count(*) from task_order where station_id=1 and status='DISPATCHED' "
                        + "and rider_id=1 and batch_id=? and ack_deadline is not null", Integer.class, first.id));
        Batch again = dispatch.run(1L, window);
        assertEquals(first.id, again.id, "同站点同窗口重复触发必须返回既有批次");
        assertEquals(1, jdbc.queryForObject(
                "select count(*) from batch where station_id=1 and window_start=?", Integer.class, window));
    }

    @Test
    void batchListAndDetailAreAvailable() {
        LocalDateTime window = LocalDateTime.of(2027, 1, 1, 10, 15);
        Batch batch = dispatch.run(1L, window);
        PageResult<Batch> page = dispatch.listBatches(1L, "2027-01-01");
        assertTrue(page.list.stream().anyMatch(b -> b.id.equals(batch.id)));
        assertEquals(batch.id, dispatch.detail(batch.id).id);
    }

    @Test
    void capacityScoreStopsOverflow() {
        jdbc.update("update task_order set status='CANCELED' where station_id=1 and status='PENDING'");
        long[][] seeds = {{62001, 2}, {62002, 4}, {62003, 3}};
        String[] tiers = {"M", "L", "F"};
        for (int i = 0; i < seeds.length; i++) {
            jdbc.update("insert into parcel(id,waybill_no,station_id,receiver_tail,size_tier,weight_kg) "
                    + "values(?,?,1,'0001',?,1)", seeds[i][0], "I31-" + seeds[i][0], tiers[i]);
            jdbc.update("insert into task_order(id,student_id,station_id,parcel_id,building,room,size_tier,price,status,created_at) "
                            + "values(?,4,1,?,'3号楼','101',?,5.00,'PENDING',?)",
                    seeds[i][0], seeds[i][0], tiers[i], LocalDateTime.of(2027, 1, 1, 9, 0).plusMinutes(i));
        }
        Batch batch = dispatch.run(1L, LocalDateTime.of(2027, 1, 1, 10, 30));
        assertEquals(2, batch.taskCount);
        assertEquals(6, batch.capacityScore);
        assertEquals(6, tasks.inTransitScore(1L));
        assertEquals("PENDING", jdbc.queryForObject(
                "select status from task_order where id=62003", String.class));
    }
}
