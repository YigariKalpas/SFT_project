package com.didian.user;

import com.didian.config.JwtUtil;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = "didian.auth.enabled=true")
@ActiveProfiles("h2")
@AutoConfigureMockMvc
@Transactional
class UserProfileIntegrationTest {
    private static final String PROFILE = "/api/user/profile";
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;
    @Autowired JdbcTemplate db;
    @Autowired JwtUtil jwt;

    private String bearer(long userId) {
        return "Bearer " + jwt.issue(userId, "STUDENT");
    }

    @BeforeEach
    void setup() {
        db.update("insert into user(id,username,password_hash,role,nick_name) values "
                + "(11001,'profile_a','test-hash-a','STUDENT','A'),"
                + "(11002,'profile_b','test-hash-b','STUDENT','B')");
    }

    @Test
    void profileOmitsPasswordHash() throws Exception {
        mvc.perform(get(PROFILE).header("Authorization", bearer(11001)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.code").value(1))
                .andExpect(jsonPath("$.data.id").value(11001))
                .andExpect(jsonPath("$.data.nickName").value("A"))
                .andExpect(jsonPath("$.data.passwordHash").doesNotExist());
    }

    @Test
    void updateOnlyEditableFieldsOnSelectedUser() throws Exception {
        String name = "名".repeat(64);
        String body = json.writeValueAsString(Map.of("nickName", name, "phoneMasked", "138****6621",
                "id", 11002, "username", "changed", "role", "ADMIN", "passwordHash", "changed"));
        mvc.perform(put(PROFILE).header("Authorization", bearer(11001)).contentType(APPLICATION_JSON).content(body))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data").value(true));
        assertEquals(1, db.queryForObject("""
                select count(*) from user where id=11001 and username='profile_a' and role='STUDENT'
                and password_hash='test-hash-a' and nick_name=? and phone_masked='138****6621'
                """, Integer.class, name));
        assertEquals("B", db.queryForObject("select nick_name from user where id=11002", String.class));
    }

    @Test
    void tooLongNicknameIsRejectedWithoutWriting() throws Exception {
        mvc.perform(put(PROFILE).header("Authorization", bearer(11001)).contentType(APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of("nickName", "x".repeat(65)))))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value(1101));
        assertEquals("A", db.queryForObject("select nick_name from user where id=11001", String.class));
    }

    @Test
    void tooLongPhoneFieldIsRejectedWithoutWriting() throws Exception {
        mvc.perform(put(PROFILE).header("Authorization", bearer(11001)).contentType(APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of("phoneMasked", "*".repeat(33)))))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value(1101));
        assertNull(db.queryForObject("select phone_masked from user where id=11001", String.class));
    }

    @Test
    void missingProfileCannotBeRead() throws Exception {
        mvc.perform(get(PROFILE).header("Authorization", bearer(11999)))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value(1101));
    }

    @Test
    void zeroRowUpdateMustNotReportSuccess() throws Exception {
        String response = mvc.perform(put(PROFILE).header("Authorization", bearer(11999)).contentType(APPLICATION_JSON)
                        .content("{\"nickName\":\"missing\"}"))
                .andReturn().getResponse().getContentAsString();
        var result = json.readTree(response);
        assertFalse(result.path("code").asInt() == 1 && result.path("data").asBoolean(),
                "未更新任何用户却返回保存成功");
    }
}
