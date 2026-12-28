package com.didian.user;

import com.didian.config.JwtUtil;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = "didian.auth.enabled=true")
@AutoConfigureMockMvc
@Transactional
class AuthTest {
    @Autowired MockMvc mvc;
    @Autowired UserMapper users;
    @Autowired JwtUtil jwt;
    @Autowired ObjectMapper json;
    @Autowired JdbcTemplate db;

    private ResultActions request(String path, String name, String password) throws Exception {
        return mvc.perform(post("/api/auth/" + path).contentType("application/json")
                .content(json.writeValueAsBytes(java.util.Map.of("username", name,
                        "password", password, "role", "STUDENT"))));
    }

    @Test
    void samePasswordProducesIndependentBcryptHashes() throws Exception {
        String password = "Abcd1234";
        request("register", "saltOne", password).andExpect(status().isOk());
        request("register", "saltTwo", password).andExpect(status().isOk());
        String first = users.byName("saltOne").passwordHash;
        String second = users.byName("saltTwo").passwordHash;
        BCryptPasswordEncoder bcrypt = new BCryptPasswordEncoder();
        assertTrue(bcrypt.matches(password, first));
        assertTrue(bcrypt.matches(password, second));
        assertFalse(first.equals(second), "相同口令应使用独立随机盐");
        assertFalse(bcrypt.matches("Wrong123", first));
    }

    @Test
    void successfulLoginBreaksConsecutivePasswordFailures() throws Exception {
        String name = "resetAttempts";
        request("register", name, "Abcd1234").andExpect(status().isOk());
        for (int i = 0; i < 4; i++) {
            request("login", name, "Wrong123").andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.code").value(1101))
                    .andExpect(jsonPath("$.data").doesNotExist());
        }
        request("login", name, "Abcd1234").andExpect(status().isOk())
                .andExpect(jsonPath("$.data.token").isNotEmpty());
        request("login", name, "Wrong123").andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(1101));
        request("login", name, "Abcd1234").andExpect(status().isOk());
    }

    @Test
    void modifiedSignatureFailsJwtVerificationAndProtectedRequest() throws Exception {
        String token = seedToken("student1");
        int start = token.lastIndexOf('.') + 1;
        String changed = token.substring(0, start) + (token.charAt(start) == 'A' ? 'B' : 'A')
                + token.substring(start + 1);
        assertNull(jwt.verify(changed));
        mvc.perform(get("/api/user/profile").header("Authorization", "Bearer " + changed))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value(1001))
                .andExpect(jsonPath("$.data").doesNotExist());
    }

    @Test
    void registerDuplicateLoginAndVerifyToken() throws Exception {
        String registration = request("register", "stu01", "Abcd1234").andExpect(status().isOk())
                .andExpect(jsonPath("$.data").isNumber()).andReturn().getResponse().getContentAsString();
        User user = users.byName("stu01");
        assertEquals(user.id.longValue(), json.readTree(registration).get("data").asLong());
        assertTrue(new BCryptPasswordEncoder().matches("Abcd1234", user.passwordHash));
        request("register", "stu01", "Abcd1234").andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.msg").value("用户名已存在"));
        assertEquals(1, db.queryForObject("select count(*) from user where username='stu01'", Integer.class));
        request("login", "stu01", "wrong123").andExpect(status().isBadRequest());
        String response = request("login", "stu01", "Abcd1234")
                .andExpect(jsonPath("$.data.role").value("STUDENT"))
                .andExpect(jsonPath("$.data.expiresIn").value(7200))
                .andReturn().getResponse().getContentAsString();
        String token = json.readTree(response).at("/data/token").asText();
        assertEquals(user.id.toString(), jwt.verify(token).get("sub"));
        mvc.perform(get("/api/user/profile").param("userId", "1")
                .header("Authorization", "Bearer " + token)).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.username").value("stu01"))
                .andExpect(jsonPath("$.data.passwordHash").doesNotExist());
    }

    @Test
    void accepts72BytePasswordAndRejects75BytesAtBothEndpoints() throws Exception {
        String password = "汉".repeat(24);
        String tooLong = password + "汉";
        request("register", "boundaryUser", password).andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(1));
        request("login", "boundaryUser", password).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.token").isNotEmpty());
        request("register", "tooLongUser", tooLong).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(1101));
        assertNull(users.byName("tooLongUser"));
        request("login", "boundaryUser", tooLong).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(1101))
                .andExpect(jsonPath("$.data").doesNotExist());
    }

    @Test
    void threeEmojiFailPasswordLengthValidationAtBothEndpoints() throws Exception {
        String password = "😀".repeat(3);
        request("register", "shortEmoji", password).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(1101));
        assertNull(users.byName("shortEmoji"));
        request("login", "student1", password).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(1101))
                .andExpect(jsonPath("$.msg").value("密码长度须为 6～64 个 Unicode 字符"))
                .andExpect(jsonPath("$.data").doesNotExist());
    }

    @Test
    void accepts63CodePointsAt72BytesForRegistrationAndLogin() throws Exception {
        String password = "a".repeat(60) + "😀".repeat(3);
        request("register", "mixedEmoji", password).andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(1));
        String body = request("login", "mixedEmoji", password).andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(1))
                .andReturn().getResponse().getContentAsString();
        String token = json.readTree(body).at("/data/token").asText();
        assertEquals(users.byName("mixedEmoji").id.toString(), jwt.verify(token).get("sub"));
    }

    @Test
    void invalidInputAndUnknownAccount() throws Exception {
        request("register", "xx", "Abcd1234").andExpect(status().isBadRequest());
        request("login", "unknown", "short").andExpect(status().isBadRequest());
        request("login", "unknown", "Abcd1234").andExpect(jsonPath("$.code").value(1101));
        request("register", "longpwd", "密".repeat(25)).andExpect(status().isBadRequest());
        request("register", "x".repeat(33), "Abcd1234").andExpect(status().isBadRequest());
        request("register", "longpwd", "a".repeat(65)).andExpect(status().isBadRequest());
    }

    @ParameterizedTest
    @ValueSource(strings = {"ADMIN", "RIDER", "STATION"})
    void rejectsPrivilegedRegistration(String role) throws Exception {
        mvc.perform(post("/api/auth/register").contentType("application/json")
                .content("""
                        {"username":"adminTest","password":"Abcd1234","role":"%s"}
                        """.formatted(role))).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(1101));
        assertNull(users.byName("adminTest"));
    }

    @Test
    void fifthFailureLocksEvenCorrectPassword() throws Exception {
        request("register", "locktest", "Abcd1234").andExpect(status().isOk());
        for (int i = 0; i < 4; i++)
            request("login", "locktest", "wrong123").andExpect(status().isBadRequest());
        request("login", "locktest", "wrong123").andExpect(status().isTooManyRequests())
                .andExpect(header().string("Retry-After", "600"))
                .andExpect(jsonPath("$.code").value(1003))
                .andExpect(jsonPath("$.data.retryAfterSeconds").value(600));
        request("login", "locktest", "Abcd1234").andExpect(status().isTooManyRequests())
                .andExpect(jsonPath("$.code").value(1003));
        seedToken("student1");
    }

    private static final class MutableClock extends Clock {
        private long millis;

        MutableClock(long millis) { this.millis = millis; }

        void setMillis(long millis) { this.millis = millis; }

        @Override public ZoneId getZone() { return ZoneOffset.UTC; }

        @Override public Clock withZone(ZoneId zone) { return this; }

        @Override public Instant instant() { return Instant.ofEpochMilli(millis); }

        @Override public long millis() { return millis; }
    }

    @Test
    void expirationAndSuccessfulLoginResetFailures() {
        MutableClock clock = new MutableClock(0L);
        LoginAttempts attempts = new LoginAttempts(clock);
        for (int i = 0; i < 4; i++) attempts.record(1, false);
        attempts.record(1, true);
        for (int i = 0; i < 4; i++) attempts.record(1, false);
        assertThrows(LoginAttempts.Locked.class, () -> attempts.record(1, false));
        clock.setMillis(599_999L);
        assertEquals(1, assertThrows(LoginAttempts.Locked.class, () -> attempts.check(1)).seconds);
        clock.setMillis(600_000L);
        attempts.check(1);
        attempts.record(1, false);
    }

    @Test
    void missingInvalidAndExpiredTokens() throws Exception {
        String path = "/api/user/profile?userId=4";
        mvc.perform(get(path)).andExpect(status().isUnauthorized()).andExpect(jsonPath("$.code").value(1001));
        JwtUtil expired = new JwtUtil(json);
        ReflectionTestUtils.setField(expired, "secret", ReflectionTestUtils.getField(jwt, "secret"));
        ReflectionTestUtils.setField(expired, "expireSeconds", -60L);
        for (String token : new String[]{"invalid", expired.issue(4, "STUDENT")}) {
            mvc.perform(get(path).header("Authorization", "Bearer " + token))
                    .andExpect(status().isUnauthorized()).andExpect(jsonPath("$.code").value(1001));
        }
    }

    private String seedToken(String name) throws Exception {
        String response = request("login", name, "Dd#123456").andExpect(status().isOk())
                .andExpect(jsonPath("$.data.expiresIn").value(7200))
                .andExpect(jsonPath("$.data.role").value(users.byName(name).role))
                .andReturn().getResponse().getContentAsString();
        return json.readTree(response).at("/data/token").asText();
    }

    @ParameterizedTest
    @CsvSource({"admin,ADMIN", "station1,STATION", "station2,STATION", "student1,STUDENT",
            "student2,STUDENT", "rider1,RIDER"})
    void seedAccountsSignRealTokens(String name, String role) throws Exception {
        var claims = jwt.verify(seedToken(name));
        assertEquals(role, claims.get("role"));
        assertEquals(users.byName(name).id.toString(), claims.get("sub"));
    }

    @Test
    void onlyAdminCanChangeRoleAndChangeIsAudited() throws Exception {
        String path = "/api/admin/users/5/role";
        String body = "{\"role\":\"STATION\"}";
        mvc.perform(put(path).header("Authorization", "Bearer " + seedToken("student1"))
                .contentType("application/json").content(body))
                .andExpect(status().isForbidden()).andExpect(jsonPath("$.code").value(1002));
        assertEquals("STUDENT", users.byId(5).role);
        mvc.perform(put(path).header("Authorization", "Bearer " + seedToken("admin"))
                .contentType("application/json").content(body)).andExpect(status().isOk());
        assertEquals("STATION", users.byId(5).role);
        assertEquals(1, db.queryForObject("""
                select count(*) from status_flow where biz_type='USER' and biz_id=5
                and from_status='STUDENT' and to_status='STATION' and operator='1'
                """, Integer.class));
    }

    @Test
    void adminCannotSkipRiderReview() throws Exception {
        mvc.perform(put("/api/admin/users/5/role").header("Authorization", "Bearer " + seedToken("admin"))
                .contentType("application/json").content("{\"role\":\"RIDER\"}"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value(1101));
        assertEquals("STUDENT", users.byId(5).role);
    }

    @ParameterizedTest
    @ValueSource(strings = {"DISPATCHED", "ACCEPTED", "TAKEN", "DELIVERING", "DELIVERED"})
    void riderWithTaskInTransitCannotBeDowngraded(String status) throws Exception {
        String adminToken = seedToken("admin");
        assertEquals("RIDER", users.byId(6).role);
        int flowCount = riderRoleFlowCount();
        assignSeedTaskToRider(status);

        mvc.perform(put("/api/admin/users/6/role").header("Authorization", "Bearer " + adminToken)
                        .contentType("application/json").content("{\"role\":\"STUDENT\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(2002))
                .andExpect(jsonPath("$.msg").value("请先完成或改派在途任务"));

        assertEquals("RIDER", users.byId(6).role);
        assertEquals(flowCount, riderRoleFlowCount());
    }

    @Test
    void riderWithOnlyCompletedTasksCanBeDowngraded() throws Exception {
        String adminToken = seedToken("admin");
        assertEquals("RIDER", users.byId(6).role);
        int flowCount = riderRoleFlowCount();
        assignSeedTaskToRider("DONE");

        mvc.perform(put("/api/admin/users/6/role").header("Authorization", "Bearer " + adminToken)
                        .contentType("application/json").content("{\"role\":\"STUDENT\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(1))
                .andExpect(jsonPath("$.data").value(true));

        assertEquals("STUDENT", users.byId(6).role);
        assertEquals(flowCount + 1, riderRoleFlowCount());
        assertEquals(1, db.queryForObject("""
                select count(*) from status_flow where biz_type='USER' and biz_id=6
                and from_status='RIDER' and to_status='STUDENT' and operator='1'
                """, Integer.class));
    }

    private void assignSeedTaskToRider(String status) {
        // 种子骑手的账号 ID 为 6，骑手档案 ID 为 1。
        assertEquals(1, db.queryForObject(
                "select count(*) from rider_profile where id=1 and user_id=6", Integer.class));
        assertEquals(1, db.update("update task_order set status=?, rider_id=1 where id=1", status));
    }

    private int riderRoleFlowCount() {
        return db.queryForObject("select count(*) from status_flow where biz_type='USER' and biz_id=6",
                Integer.class);
    }

    @Test
    void concurrentFailuresLockOnlyOneAccount() {
        LoginAttempts attempts = new LoginAttempts(Clock.fixed(java.time.Instant.EPOCH, java.time.ZoneOffset.UTC));
        long locked = java.util.stream.IntStream.range(0, 12).parallel().filter(i -> {
            try {
                attempts.record(1, false);
                return false;
            } catch (LoginAttempts.Locked expected) {
                return true;
            }
        }).count();
        assertEquals(8, locked);
        assertThrows(LoginAttempts.Locked.class, () -> attempts.record(1, true));
        attempts.check(2);
    }

    @Test
    void reviewRequiresStationAndPromotesApplicant() throws Exception {
        String token = seedToken("student2");
        String result = mvc.perform(post("/api/rider/apply").header("Authorization", "Bearer " + token)
                .contentType("application/json").content("{\"userId\":1,\"studentNo\":\"2026123456\"}"))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        long id = json.readTree(result).at("/data/applicationId").asLong();
        String path = "/api/admin/rider/" + id + "/review";
        String body = "{\"result\":\"APPROVED\"}";
        mvc.perform(put(path).header("Authorization", "Bearer " + token)
                .contentType("application/json").content(body)).andExpect(status().isForbidden());
        mvc.perform(put(path).header("Authorization", "Bearer " + seedToken("station1"))
                .contentType("application/json").content(body))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.role").value("RIDER"));
        assertEquals("RIDER", users.byId(5).role);
        assertEquals(1, db.queryForObject("""
                select count(*) from status_flow where biz_type='USER' and biz_id=5
                and from_status='STUDENT' and to_status='RIDER' and operator='2'
                """, Integer.class));
        mvc.perform(post("/api/rider/apply").header("Authorization", "Bearer " + token)
                .contentType("application/json").content("{\"studentNo\":\"2026123456\"}"))
                .andExpect(status().isForbidden()).andExpect(jsonPath("$.code").value(1002));
        assertEquals("ADMIN", users.byId(1).role);
        assertEquals("RIDER", jwt.verify(seedToken("student2")).get("role"));
    }

    @Test
    void rejectedRiderApplicationReturnsStudentAndKeepsRole() throws Exception {
        long applicantId = users.byName("student2").id;
        String application = mvc.perform(post("/api/rider/apply")
                        .header("Authorization", "Bearer " + seedToken("student2"))
                        .contentType("application/json").content("""
                                {"studentNo":"2026123457"}
                                """))
                .andExpect(status().isOk()).andExpect(jsonPath("$.code").value(1))
                .andReturn().getResponse().getContentAsString();
        long applicationId = json.readTree(application).at("/data/applicationId").asLong();
        assertTrue(applicationId > 0);

        mvc.perform(put("/api/admin/rider/{id}/review", applicationId)
                        .header("Authorization", "Bearer " + seedToken("station1"))
                        .contentType("application/json").content("""
                                {"result":"REJECTED","reason":"Scheduling conflict"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(1))
                .andExpect(jsonPath("$.data.role").value("STUDENT"));

        assertEquals("STUDENT", users.byId(applicantId).role);
        assertEquals(1, db.queryForObject("""
                select count(*) from rider_profile
                where id=? and user_id=? and status='REJECTED' and reject_reason=?
                """, Integer.class, applicationId, applicantId, "Scheduling conflict"));
    }
}
