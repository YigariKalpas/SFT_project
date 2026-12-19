package com.didian.user;

import com.didian.config.JwtUtil;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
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
    @MockBean PasswordHasher passwords;

    private ResultActions request(String path, String name, String password) throws Exception {
        return mvc.perform(post("/api/auth/" + path).contentType("application/json")
                .content(json.writeValueAsBytes(java.util.Map.of("username", name,
                        "password", password, "role", "STUDENT"))));
    }

    @Test
    void registerDuplicateLoginAndVerifyToken() throws Exception {
        when(passwords.hash("Abcd1234")).thenReturn("test-hash");
        when(passwords.matches("Abcd1234", "test-hash")).thenReturn(true);
        request("register", "testuser", "Abcd1234").andExpect(status().isOk())
                .andExpect(jsonPath("$.data").isNumber());
        User user = users.byName("testuser");
        assertEquals("test-hash", user.passwordHash);
        request("register", "testuser", "Abcd1234").andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.msg").value("用户名已存在"));
        request("login", "testuser", "wrong123").andExpect(status().isBadRequest());
        String response = request("login", "testuser", "Abcd1234")
                .andExpect(jsonPath("$.data.role").value("STUDENT"))
                .andExpect(jsonPath("$.data.expiresIn").value(7200))
                .andReturn().getResponse().getContentAsString();
        String token = json.readTree(response).at("/data/token").asText();
        assertEquals(user.id.toString(), jwt.verify(token).get("sub"));
        mvc.perform(get("/api/user/profile").param("userId", user.id.toString())
                .header("Authorization", "Bearer " + token)).andExpect(status().isOk());
    }

    @Test
    void invalidInputAndUnknownAccount() throws Exception {
        request("register", "xx", "Abcd1234").andExpect(status().isBadRequest());
        request("login", "unknown", "short").andExpect(status().isBadRequest());
        request("login", "unknown", "Abcd1234").andExpect(jsonPath("$.code").value(1101));
        mvc.perform(post("/api/auth/register").contentType("application/json")
                .content("""
                        {"username":"adminTest","password":"Abcd1234","role":"ADMIN"}
                        """)).andExpect(status().isBadRequest());
        verifyNoInteractions(passwords);
    }

    @Test
    void fifthFailureLocksEvenCorrectPassword() throws Exception {
        when(passwords.hash("Abcd1234")).thenReturn("locked-hash");
        when(passwords.matches("Abcd1234", "locked-hash")).thenReturn(true);
        request("register", "locktest", "Abcd1234").andExpect(status().isOk());
        for (int i = 0; i < 4; i++)
            request("login", "locktest", "wrong123").andExpect(status().isBadRequest());
        request("login", "locktest", "wrong123").andExpect(status().isTooManyRequests())
                .andExpect(header().string("Retry-After", "600"));
        request("login", "locktest", "Abcd1234").andExpect(status().isTooManyRequests());
        verify(passwords, never()).matches("Abcd1234", "locked-hash");
    }

    @Test
    void expirationAndSuccessfulLoginResetFailures() {
        Clock clock = mock(Clock.class);
        LoginAttempts attempts = new LoginAttempts(clock);
        for (int i = 0; i < 4; i++) attempts.record(1, false);
        attempts.record(1, true);
        for (int i = 0; i < 4; i++) attempts.record(1, false);
        assertThrows(LoginAttempts.Locked.class, () -> attempts.record(1, false));
        when(clock.millis()).thenReturn(600_000L);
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
}
