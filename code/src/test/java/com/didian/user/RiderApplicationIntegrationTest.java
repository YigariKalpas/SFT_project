package com.didian.user;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.apache.ibatis.executor.Executor;
import org.apache.ibatis.mapping.MappedStatement;
import org.apache.ibatis.plugin.Interceptor;
import org.apache.ibatis.plugin.Intercepts;
import org.apache.ibatis.plugin.Invocation;
import org.apache.ibatis.plugin.Signature;
import org.apache.ibatis.session.ResultHandler;
import org.apache.ibatis.session.RowBounds;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "didian.auth.enabled=true",
        "spring.datasource.url=jdbc:h2:mem:i12_rider_application;MODE=MySQL;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1;NON_KEYWORDS=USER,DAY,VALUE,KEY,YEAR,MONTH,TYPE,ROW"
})
@AutoConfigureMockMvc
class RiderApplicationIntegrationTest {
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;
    @Autowired JdbcTemplate db;
    @Autowired RiderMapper riders;
    @Autowired RequestBarriers barriers;

    @Test
    void repeatedPendingApplicationReturnsSameIdAndKeepsOneRow() throws Exception {
        String token = login("student1");
        long student = userId("student1");
        long first = submitApplication(token, "2026121201");
        long second = submitApplication(token, "2026121201");

        assertAll(
                () -> assertEquals(first, second, "重复申请应返回首次申请 ID"),
                () -> assertEquals(1, db.queryForObject(
                        "select count(*) from rider_profile where user_id=?", Integer.class, student),
                        "同一学生只应有一条申请记录"),
                () -> assertEquals("PENDING", db.queryForObject(
                        "select status from rider_profile where id=? and user_id=?", String.class, first, student))
        );
    }

    @Test
    void concurrentPendingApplicationsReturnSameIdAndKeepOneRow() throws Exception {
        String username = "i12_concurrent";
        mvc.perform(post("/api/auth/register").contentType(APPLICATION_JSON)
                        .content(json.writeValueAsBytes(Map.of("username", username, "password", "Dd#123456"))))
                .andExpect(status().isOk()).andExpect(jsonPath("$.code").value(1));
        String token = login(username);
        long student = userId(username);

        // 两个申请事务同时到达用户行锁，由 H2 决定谁先获得锁。
        barriers.applyGate = new CyclicBarrier(2);
        ExecutorService workers = Executors.newFixedThreadPool(2);
        try {
            Future<Long> first = workers.submit(() -> submitApplication(token, "2026121203"));
            Future<Long> second = workers.submit(() -> submitApplication(token, "2026121203"));
            long application = first.get(15, TimeUnit.SECONDS);
            assertEquals(application, second.get(15, TimeUnit.SECONDS).longValue());
            assertEquals(List.of(application), db.queryForList(
                    "select id from rider_profile where user_id=?", Long.class, student));
            assertEquals("PENDING", db.queryForObject(
                    "select status from rider_profile where id=?", String.class, application));
        } finally {
            barriers.applyGate = null;
            workers.shutdownNow();
            assertTrue(workers.awaitTermination(10, TimeUnit.SECONDS));
        }
    }

    @Test
    void concurrentApprovalsUpdateRoleAndWriteAuditExactlyOnce() throws Exception {
        long student = userId("student2");
        long application = submitApplication(login("student2"), "2026121202");
        String firstToken = login("station1");
        String secondToken = login("station2");
        long firstActor = userId("station1");
        long secondActor = userId("station2");
        int before = flowCount(student);

        // 两个请求各自开启事务，在执行真实的 MyBatis 更新之前会合。
        barriers.reviewGate = new CyclicBarrier(2);
        ExecutorService workers = Executors.newFixedThreadPool(2);
        try {
            Future<JsonNode> first = workers.submit(() -> approve(application, firstToken));
            Future<JsonNode> second = workers.submit(() -> approve(application, secondToken));
            JsonNode firstReply = first.get(15, TimeUnit.SECONDS);
            JsonNode secondReply = second.get(15, TimeUnit.SECONDS);
            int firstCode = firstReply.path("code").asInt();
            int secondCode = secondReply.path("code").asInt();
            assertEquals(List.of(1, 2002), List.of(firstCode, secondCode).stream().sorted().toList());
            JsonNode winner = firstCode == 1 ? firstReply : secondReply;
            long winnerId = firstCode == 1 ? firstActor : secondActor;

            assertEquals("RIDER", winner.at("/data/role").asText());
            assertEquals("ACTIVE", db.queryForObject(
                    "select status from rider_profile where id=?", String.class, application));
            assertEquals("RIDER", db.queryForObject("select role from user where id=?", String.class, student));
            assertEquals(before + 1, flowCount(student));
            assertEquals(List.of(Long.toString(winnerId)), db.queryForList("""
                    select operator from status_flow where biz_type='USER' and biz_id=?
                    and from_status='STUDENT' and to_status='RIDER'
                    """, String.class, student));
        } finally {
            barriers.reviewGate = null;
            workers.shutdownNow();
            assertTrue(workers.awaitTermination(10, TimeUnit.SECONDS));
        }
    }

    private String login(String username) throws Exception {
        String response = mvc.perform(post("/api/auth/login").contentType(APPLICATION_JSON)
                        .content(json.writeValueAsBytes(Map.of("username", username, "password", "Dd#123456"))))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.token").isNotEmpty())
                .andReturn().getResponse().getContentAsString();
        return "Bearer " + json.readTree(response).at("/data/token").asText();
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" \t"})
    void rejectionRequiresNonBlankReason(String reason) throws Exception {
        String student = registerStudent();
        long application = submitApplication(login(student), "2026121210");
        var request = json.createObjectNode().put("result", "REJECTED");
        if (reason != null) request.put("reason", reason);
        mvc.perform(put("/api/admin/rider/{id}/review", application)
                        .header("Authorization", login("station1")).contentType(APPLICATION_JSON)
                        .content(json.writeValueAsBytes(request)))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value(1101));

        assertEquals(1, db.queryForObject("""
                select count(*) from rider_profile where id=? and user_id=?
                and status='PENDING' and reject_reason is null and approved_at is null
                """, Integer.class, application, userId(student)));
    }

    @Test
    void rejectionReasonLongerThanColumnIsBadRequest() throws Exception {
        String student = registerStudent();
        long application = submitApplication(login(student), "2026121213");
        String reason = "理".repeat(256);
        mvc.perform(put("/api/admin/rider/{id}/review", application)
                        .header("Authorization", login("station1")).contentType(APPLICATION_JSON)
                        .content(json.writeValueAsBytes(Map.of("result", "REJECTED", "reason", reason))))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value(1101));
        assertEquals(1, db.queryForObject("""
                select count(*) from rider_profile where id=? and user_id=?
                and status='PENDING' and reject_reason is null and approved_at is null
                """, Integer.class, application, userId(student)));
    }

    @Test
    void rejectedStudentCanReapplyAfterCooldown() throws Exception {
        String student = registerStudent();
        String token = login(student);
        String studentNo = "2026121211";
        long rejected = submitApplication(token, studentNo);
        String reason = "可排班时间不足";
        mvc.perform(put("/api/admin/rider/{id}/review", rejected)
                        .header("Authorization", login("station1")).contentType(APPLICATION_JSON)
                        .content(json.writeValueAsBytes(Map.of("result", "REJECTED", "reason", reason))))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.role").value("STUDENT"));

        assertEquals(1, db.update("""
                update rider_profile set approved_at=timestampadd(day, -29, current_timestamp)
                where id=? and status='REJECTED' and reject_reason=? and approved_at is not null
                """, rejected, reason));
        mvc.perform(post("/api/rider/apply").header("Authorization", token).contentType(APPLICATION_JSON)
                        .content(json.writeValueAsBytes(Map.of("studentNo", studentNo))))
                .andExpect(status().isOk()).andExpect(jsonPath("$.code").value(2002));
        long studentId = userId(student);
        assertEquals(List.of(rejected), db.queryForList(
                "select id from rider_profile where user_id=?", Long.class, studentId));

        assertEquals(1, db.update("""
                update rider_profile set approved_at=timestampadd(day, -31, current_timestamp) where id=?
                """, rejected));
        long next = submitApplication(token, studentNo);
        assertNotEquals(rejected, next);
        assertEquals(List.of("REJECTED", "PENDING"), db.queryForList(
                "select status from rider_profile where user_id=? order by id", String.class, studentId));
    }

    @Test
    void cooldownEndsAtThirtyDaysFromRejectionTimestamp() throws Exception {
        String student = registerStudent();
        long studentId = userId(student);
        LocalDateTime rejectedAt = LocalDateTime.of(2026, 11, 15, 14, 30);
        db.update("""
                insert into rider_profile(user_id,student_no,status,reject_reason,approved_at)
                values (?,?,'REJECTED',?,?)
                """, studentId, "2026121212", "可排班时间不足", rejectedAt);
        LocalDateTime expiresAt = rejectedAt.plusDays(30);
        assertEquals(1, riders.countRecentRejections(studentId, expiresAt.minusSeconds(1)));
        assertEquals(0, riders.countRecentRejections(studentId, expiresAt));
        assertEquals(0, riders.countRecentRejections(studentId, expiresAt.plusSeconds(1)));
    }

    private String registerStudent() throws Exception {
        String username = "i12_" + UUID.randomUUID().toString().substring(0, 12);
        mvc.perform(post("/api/auth/register").contentType(APPLICATION_JSON)
                        .content(json.writeValueAsBytes(Map.of("username", username, "password", "Dd#123456"))))
                .andExpect(status().isOk()).andExpect(jsonPath("$.code").value(1));
        return username;
    }

    private long submitApplication(String authorization, String studentNo) throws Exception {
        String response = mvc.perform(post("/api/rider/apply").header("Authorization", authorization)
                        .contentType(APPLICATION_JSON).content(json.writeValueAsBytes(Map.of("studentNo", studentNo))))
                .andExpect(status().isOk()).andExpect(jsonPath("$.code").value(1))
                .andExpect(jsonPath("$.data.status").value("PENDING"))
                .andExpect(jsonPath("$.data.applicationId").isNumber())
                .andReturn().getResponse().getContentAsString();
        return json.readTree(response).at("/data/applicationId").asLong();
    }

    private JsonNode approve(long application, String authorization) throws Exception {
        String response = mvc.perform(put("/api/admin/rider/{id}/review", application)
                        .header("Authorization", authorization).contentType(APPLICATION_JSON)
                        .content("{\"result\":\"APPROVED\"}"))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        return json.readTree(response);
    }

    private long userId(String username) {
        return db.queryForObject("select id from user where username=?", Long.class, username);
    }

    private int flowCount(long userId) {
        return db.queryForObject("select count(*) from status_flow where biz_type='USER' and biz_id=?",
                Integer.class, userId);
    }

    @TestConfiguration
    static class TestConfig {
        @Bean RequestBarriers requestBarriers() { return new RequestBarriers(); }
    }

    @Intercepts({
            @Signature(type = Executor.class, method = "query",
                    args = {MappedStatement.class, Object.class, RowBounds.class, ResultHandler.class}),
            @Signature(type = Executor.class, method = "update",
                    args = {MappedStatement.class, Object.class})
    })
    static class RequestBarriers implements Interceptor {
        volatile CyclicBarrier applyGate;
        volatile CyclicBarrier reviewGate;

        @Override
        public Object intercept(Invocation invocation) throws Throwable {
            MappedStatement statement = (MappedStatement) invocation.getArgs()[0];
            CyclicBarrier current = null;
            if (statement.getId().equals(UserMapper.class.getName() + ".lockById")) current = applyGate;
            if (statement.getId().equals(RiderMapper.class.getName() + ".review")) current = reviewGate;
            if (current != null) current.await(8, TimeUnit.SECONDS);
            return invocation.proceed();
        }
    }
}
