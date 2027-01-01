package com.didian.billing;

import com.didian.task.TaskMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.NONE)
@ActiveProfiles("h2")
@Transactional
class WorkdayIntegrationTest {
    private static final LocalDate DAY = LocalDate.of(2026, 12, 31);
    private static final long RIDER = 1L;
    private static final LocalDateTime NOON = DAY.atTime(12, 0);

    @Autowired private JdbcTemplate jdbc;
    @Autowired private WorkdayService service;
    @Autowired private WorkdayMapper workdays;
    @Autowired private TaskMapper tasks;

    private long parcelId = 41000;

    private void task(long rider, String kg, String status, LocalDateTime delivered) {
        long id = ++parcelId;
        jdbc.update("""
                insert into parcel(id, waybill_no, station_id, receiver_tail, size_tier, weight_kg)
                values (?, ?, 1, '1234', 'M', ?)
                """, id, "I41-" + id, new BigDecimal(kg));
        jdbc.update("""
                insert into task_order(student_id, rider_id, station_id, parcel_id, building, room,
                                       size_tier, price, status, accepted_at, delivered_at, confirmed_at)
                values (1, ?, 1, ?, 'A', '101', 'M', 3, ?, ?, ?, ?)
                """, rider, id, status, delivered == null ? NOON : delivered.minusMinutes(62),
                delivered, "DONE".equals(status) ? delivered.plusHours(1) : null);
    }

    private void assertTotals(LocalDate day, double kg, int count) {
        assertEquals(kg, tasks.weightOfDay(RIDER, day), 0.000001);
        assertEquals(count, tasks.countOfDay(RIDER, day));
    }

    private int rows() {
        return jdbc.queryForObject("select count(*) from workday where rider_id=? and day=?",
                Integer.class, RIDER, DAY);
    }

    private void assertValid(String kg, int count) {
        assertEquals(1, rows());
        assertEquals(1, jdbc.queryForObject("""
                select count(*) from workday where rider_id=? and day=? and status='VALID'
                and total_weight_kg=? and task_count=?
                """, Integer.class, RIDER, DAY, new BigDecimal(kg), count));
    }

    @Test
    void noTasksLeavesNoRecord() {
        assertTotals(DAY, 0, 0);
        assertFalse(service.judge(RIDER, DAY));
        assertEquals(0, rows());
    }

    @Test
    void onlyDeliveredAndDoneWithDeliveryTimeCountForThisRider() {
        task(RIDER, "2.3", "DELIVERED", NOON);
        task(RIDER, "1.8", "DONE", NOON);
        task(RIDER, "4", "DELIVERING", NOON);
        task(RIDER, "5", "DELIVERED", null);
        task(2L, "6", "DONE", NOON);
        assertTotals(DAY, 4.1, 2);
    }

    @Test
    void deliveryAfterMidnightBelongsOnlyToNextDay() {
        // TC-B-08，前一天 22:59 接单。
        task(RIDER, "2.5", "DELIVERED", DAY.plusDays(1).atTime(0, 1));
        assertTotals(DAY, 0, 0);
        assertTotals(DAY.plusDays(1), 2.5, 1);
    }

    @Test
    void laterConfirmationDoesNotMoveDeliveryToNextDay() {
        task(RIDER, "2", "DONE", DAY.atTime(23, 59));
        assertTotals(DAY, 2, 1);
        assertTotals(DAY.plusDays(1), 0, 0);
    }

    @Test
    void belowBothThresholdsDoesNotInsert() {
        for (int i = 0; i < 8; i++) task(RIDER, "2.2", "DONE", NOON);
        task(RIDER, "2.3", "DELIVERED", NOON);
        assertTotals(DAY, 19.9, 9);
        assertFalse(service.judge(RIDER, DAY));
        assertEquals(0, rows());
    }

    @Test
    void exactlyTwentyKgPersistsValidDay() {
        for (int i = 0; i < 8; i++) task(RIDER, "2.5", "DELIVERED", NOON);
        assertTotals(DAY, 20, 8);
        assertTrue(service.judge(RIDER, DAY));
        assertValid("20", 8);
    }

    @Test
    void exactlyTenLightTasksPersistValidDay() {
        for (int i = 0; i < 10; i++) task(RIDER, "0.5", "DONE", NOON);
        assertTotals(DAY, 5, 10);
        assertTrue(service.judge(RIDER, DAY));
        assertValid("5", 10);
    }

    @Test
    void repeatedJudgmentKeepsOneRecord() {
        for (int i = 0; i < 10; i++) task(RIDER, "2", "DONE", NOON);
        service.judge(RIDER, DAY);
        service.judge(RIDER, DAY);
        assertValid("20", 10);
    }

    @Test
    void mapperBindsActualWorkdayFields() {
        Workday record = new Workday();
        record.riderId = RIDER;
        record.day = DAY;
        record.totalWeightKg = new BigDecimal("21.3");
        record.taskCount = 9;
        assertEquals(1, workdays.insertIfValid(record));
        assertValid("21.3", 9);
    }
}
