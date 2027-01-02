package com.didian.user;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "didian.auth.enabled=true",
        "didian.schedule.enabled=false",
        "spring.datasource.url=jdbc:h2:mem:i13_rider_shift;MODE=MySQL;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1;NON_KEYWORDS=USER,DAY,VALUE,KEY,YEAR,MONTH,TYPE,ROW"
})
@ActiveProfiles("h2")
@AutoConfigureMockMvc
class RiderShiftIntegrationTest {
    private static final long STATION = 1L;
    private static final String START = "00:00:00";
    private static final String END = "23:59:59";

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;
    @Autowired JdbcTemplate db;
    @Autowired RiderMapper riders;

    @Test
    void activeRiderBecomesCandidateAfterStationManagerSchedulesShift() throws Exception {
        long riderId = 13001L;
        createProfile(riderId, "RIDER", "ACTIVE");
        assertFalse(candidateIds().contains(riderId));
        LocalDate today = today();

        String body = requestShift(riderId, today, START, END)
                .andExpect(status().isOk()).andExpect(jsonPath("$.code").value(1))
                .andExpect(jsonPath("$.data.shiftId").isNumber())
                .andReturn().getResponse().getContentAsString();

        long shiftId = json.readTree(body).at("/data/shiftId").asLong();
        assertEquals(1, db.queryForObject(
                "select count(*) from shift where id=? and rider_id=? and day=?",
                Integer.class, shiftId, riderId, today));
        assertTrue(candidateIds().contains(riderId));
    }

    @Test
    void pendingRiderIsExcludedEvenWithAnExistingShift() {
        long riderId = 13002L;
        createProfile(riderId, "STUDENT", "PENDING");
        // 直接准备已有班次，验证候选查询确实按审核状态过滤。
        assertEquals(1, db.update("""
                insert into shift(rider_id,day,start_time,end_time)
                values (?,current_date,TIME '00:00:00',TIME '23:59:59')
                """, riderId));

        assertFalse(candidateIds().contains(riderId));
    }

    @Test
    void stationManagerCannotScheduleAnUnknownRiderProfile() throws Exception {
        long riderId = 13999L;
        requestShift(riderId, today(), START, END)
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value(1101));
        assertNoShifts(riderId);
    }

    @ParameterizedTest
    @CsvSource({"13003,STUDENT,PENDING", "13004,STUDENT,REJECTED", "13005,RIDER,DISABLED"})
    void stationManagerCannotScheduleAnInactiveRider(long riderId, String role, String profileStatus)
            throws Exception {
        createProfile(riderId, role, profileStatus);
        requestShift(riderId, today(), START, END)
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value(1101));
        assertNoShifts(riderId);
    }

    @ParameterizedTest
    @CsvSource({"13006,09:00:00,09:00:00", "13007,10:00:00,09:00:00"})
    void stationManagerCannotScheduleAnEmptyOrReversedShift(long riderId, String start, String end)
            throws Exception {
        createProfile(riderId, "RIDER", "ACTIVE");
        requestShift(riderId, today(), start, end)
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value(1101));
        assertNoShifts(riderId);
    }

    private ResultActions requestShift(long riderId, LocalDate day, String start, String end) throws Exception {
        return mvc.perform(post("/api/shift").header("Authorization", stationAuthorization())
                .contentType(APPLICATION_JSON).content(json.writeValueAsBytes(Map.of(
                        "riderId", riderId, "day", day.toString(), "start", start, "end", end))));
    }

    private LocalDate today() {
        return db.queryForObject("select current_date", LocalDate.class);
    }

    private void assertNoShifts(long riderId) {
        assertEquals(0, db.queryForObject("select count(*) from shift where rider_id=?", Integer.class, riderId));
    }

    private void createProfile(long riderId, String role, String profileStatus) {
        long userId = riderId + 1000;
        db.update("insert into user(id,username,password_hash,role,station_id) values (?,?,?,?,?)",
                userId, "i13_shift_" + userId, "test-unused", role, STATION);
        db.update("insert into rider_profile(id,user_id,student_no,status) values (?,?,?,?)",
                riderId, userId, Long.toString(userId), profileStatus);
    }

    private String stationAuthorization() throws Exception {
        String body = mvc.perform(post("/api/auth/login").contentType(APPLICATION_JSON)
                        .content(json.writeValueAsBytes(Map.of("username", "station1", "password", "Dd#123456"))))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.role").value("STATION"))
                .andExpect(jsonPath("$.data.token").isNotEmpty())
                .andReturn().getResponse().getContentAsString();
        return "Bearer " + json.readTree(body).at("/data/token").asText();
    }

    private List<Long> candidateIds() {
        return riders.availableToday(STATION).stream().map(rider -> rider.id).toList();
    }
}
