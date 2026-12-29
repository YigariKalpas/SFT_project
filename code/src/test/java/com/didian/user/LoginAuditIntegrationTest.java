package com.didian.user;

import com.didian.config.JwtUtil;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = {
        "didian.auth.enabled=true",
        "spring.datasource.url=jdbc:h2:mem:login_audit;MODE=MySQL;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1;NON_KEYWORDS=USER,DAY,VALUE,KEY,YEAR,MONTH,TYPE,ROW"
})
@AutoConfigureMockMvc
class LoginAuditIntegrationTest {
    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate db;
    @Autowired UserMapper users;
    @Autowired ObjectMapper json;
    @Autowired RecordingJwt jwt;

    // Each HTTP request completes its own transaction before the database assertions.
    @Test
    void everySuccessfulLoginCommitsOneAuditRow() throws Exception {
        long id = users.byName("student1").id;
        int before = flowCount(id);
        for (int i = 1; i <= 2; i++) {
            String body = login("student1").andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(1)).andReturn().getResponse().getContentAsString();
            assertEquals(Long.toString(id), jwt.verify(json.readTree(body).at("/data/token").asText()).get("sub"));
            assertEquals(before + i, flowCount(id));
        }
        assertEquals(before + 2, db.queryForObject("""
                select count(*) from status_flow where biz_type='USER' and biz_id=?
                and to_status='LOGIN_SUCCESS' and from_status is null and operator=?
                and created_at is not null and reason is null
                """, Integer.class, id, Long.toString(id)));
    }

    @Test
    void rejectedAuditInsertReturns5000WithoutCallingSigner() throws Exception {
        long id = users.byName("student2").id;
        int before = flowCount(id);
        int calls = jwt.calls;
        db.execute("alter table status_flow add constraint reject_test_login check "
                + "(biz_type <> 'USER' or to_status <> 'LOGIN_SUCCESS' or biz_id <> " + id + ")");
        try {
            expectSystemError(login("student2"));
            assertEquals(calls, jwt.calls);
            assertEquals(before, flowCount(id));
        } finally {
            db.execute("alter table status_flow drop constraint reject_test_login");
        }
    }

    @Test
    void failureAfterAuditInsertRollsBackTheRow() throws Exception {
        long id = users.byName("station1").id;
        int before = flowCount(id);
        int calls = jwt.calls;
        jwt.failSigning = true;
        try {
            expectSystemError(login("station1"));
            assertEquals(calls + 1, jwt.calls);
            assertEquals(before, flowCount(id));
        } finally {
            jwt.failSigning = false;
        }
    }

    private ResultActions login(String name) throws Exception {
        return mvc.perform(post("/api/auth/login").contentType("application/json")
                .content(json.writeValueAsBytes(Map.of("username", name, "password", "Dd#123456"))));
    }

    private void expectSystemError(ResultActions result) throws Exception {
        result.andExpect(status().isInternalServerError()).andExpect(jsonPath("$.code").value(5000))
                .andExpect(jsonPath("$.data").doesNotExist());
    }

    private int flowCount(long id) {
        return db.queryForObject("""
                select count(*) from status_flow where biz_type='USER' and biz_id=? and to_status='LOGIN_SUCCESS'
                """, Integer.class, id);
    }

    @TestConfiguration
    static class Config {
        @Bean @Primary
        RecordingJwt recordingJwt(ObjectMapper json) { return new RecordingJwt(json); }
    }

    static class RecordingJwt extends JwtUtil {
        int calls;
        boolean failSigning;

        RecordingJwt(ObjectMapper json) { super(json); }

        @Override
        public String issue(long userId, String role) {
            calls++;
            if (failSigning) throw new IllegalStateException("Test signing failure");
            return super.issue(userId, role);
        }
    }
}
