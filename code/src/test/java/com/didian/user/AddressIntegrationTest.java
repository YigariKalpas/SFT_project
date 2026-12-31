package com.didian.user;

import com.didian.config.JwtUtil;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.apache.ibatis.executor.Executor;
import org.apache.ibatis.mapping.MappedStatement;
import org.apache.ibatis.plugin.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = "didian.auth.enabled=true")
@ActiveProfiles("h2")
@AutoConfigureMockMvc
class AddressIntegrationTest {
    private static final String PATH = "/api/user/address";
    private static final long A = 11101, B = 11102;
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;
    @Autowired JdbcTemplate db;
    @Autowired AddressMapper mapper;
    @Autowired WriteProbe probe;
    @Autowired JwtUtil jwt;

    private String bearer(long userId) {
        return "Bearer " + jwt.issue(userId, "STUDENT");
    }

    // 不给测试加外层事务，直接观察业务写入是否原子提交。
    @TestConfiguration
    static class ProbeConfig {
        @Bean WriteProbe writeProbe() { return new WriteProbe(); }
    }

    @Intercepts(@Signature(type = Executor.class, method = "update",
            args = {MappedStatement.class, Object.class}))
    static class WriteProbe implements Interceptor {
        String failAfter;
        boolean wrote;

        @Override
        public Object intercept(Invocation invocation) throws Throwable {
            Object rows = invocation.proceed();
            String method = ((MappedStatement) invocation.getArgs()[0]).getId();
            if (failAfter != null && method.equals(AddressMapper.class.getName() + "." + failAfter)) {
                assertEquals(1, rows);
                wrote = true;
                throw new IllegalStateException("I-11 after " + failAfter);
            }
            return rows;
        }
    }

    @BeforeEach
    void setup() {
        db.update("insert into user(id,username,password_hash,role) values "
                + "(?,'addr_a','test-hash-a','STUDENT'),(?,'addr_b','test-hash-b','STUDENT')", A, B);
    }

    @AfterEach
    void cleanup() {
        probe.failAfter = null;
        probe.wrote = false;
        db.update("delete from address where user_id in (?,?)", A, B);
        db.update("delete from status_flow where biz_type='ADDRESS' and operator in (?,?)", Long.toString(A), Long.toString(B));
        db.update("delete from user where id in (?,?)", A, B);
    }

    private long seed(long owner, String building, boolean primary) {
        db.update("insert into address(user_id,building,room,is_default) values(?,?,'305',?)",
                owner, building, primary ? 1 : 0);
        return db.queryForObject("select id from address where user_id=? and building=?",
                Long.class, owner, building);
    }

    private String body(String building, String room, boolean primary, String note) throws Exception {
        return json.writeValueAsString(Map.of("building", building, "room", room,
                "isDefault", primary, "note", note));
    }

    // 身份来自真实 JWT；不再使用 feature/user 的 userId 过渡参数。
    private ResultActions add(String payload) throws Exception {
        return mvc.perform(post(PATH).header("Authorization", bearer(A))
                .contentType(APPLICATION_JSON).content(payload));
    }

    private ResultActions edit(long id, boolean primary) throws Exception {
        return mvc.perform(put(PATH + "/{id}", id).header("Authorization", bearer(A))
                .contentType(APPLICATION_JSON).content(body("13栋", "406", primary, "new")));
    }

    private ResultActions remove(long id) throws Exception {
        return mvc.perform(delete(PATH + "/{id}", id).header("Authorization", bearer(A)));
    }

    private void onlyDefault(long owner, long expected) {
        assertEquals(java.util.List.of(expected), db.queryForList(
                "select id from address where user_id=? and is_default=1", Long.class, owner));
    }

    @Test
    void noOtherUsersAddressesInEmptyList() throws Exception {
        seed(B, "12栋", true);
        mvc.perform(get(PATH).header("Authorization", bearer(A)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data").isEmpty());
    }

    @Test
    void defaultComesFirstAndListContainsOnlyOwner() throws Exception {
        long ordinary = seed(A, "11栋", false);
        long primary = seed(A, "12栋", true);
        seed(B, "12栋", true);
        mvc.perform(get(PATH).header("Authorization", bearer(A)))
                .andExpect(jsonPath("$.data.length()").value(2))
                .andExpect(jsonPath("$.data[0].id").value((int) primary))
                .andExpect(jsonPath("$.data[0].isDefault").value(true))
                .andExpect(jsonPath("$.data[1].id").value((int) ordinary));
    }

    @Test
    void createEditDeleteOrdinaryAddress() throws Exception {
        long old = seed(A, "10栋", true);
        String result = add(body("12栋", "305", false, "test"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.code").value(1))
                .andReturn().getResponse().getContentAsString();
        long id = json.readTree(result).get("data").asLong();
        assertTrue(id > 0);
        edit(id, false).andExpect(jsonPath("$.data").value(true));
        assertEquals(1, db.queryForObject("""
                select count(*) from address where id=? and user_id=? and building='13栋'
                and room='406' and note='new' and is_default=0
                """, Integer.class, id, A));
        remove(id).andExpect(jsonPath("$.data").value(true));
        assertEquals(0, db.queryForObject("select count(*) from address where id=?", Integer.class, id));
        onlyDefault(A, old);
    }

    @Test
    void maximumFieldLengthsAreAccepted() throws Exception {
        add(body("楼".repeat(32), "1".repeat(16), true, "x".repeat(128)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.code").value(1));
        assertEquals(1, mapper.listByUser(A).size());
    }

    @ParameterizedTest
    @CsvSource({"0,1,0", "1,0,0", "33,1,0", "1,17,0", "1,1,129"})
    void invalidFieldsLeaveDefaultUntouched(int building, int room, int note) throws Exception {
        long old = seed(A, "10栋", true);
        add(body(building == 0 ? " " : "a".repeat(building), "1".repeat(room), true, "n".repeat(note)))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value(1101));
        onlyDefault(A, old);
        assertEquals(1, mapper.listByUser(A).size());
    }

    @Test
    void mapperRejectsWritesForDifferentOwner() {
        long other = seed(B, "12栋", true);
        Address change = new Address();
        change.id = other;
        change.userId = A;
        change.building = "13栋";
        change.room = "406";
        assertEquals(0, mapper.update(change));
        assertEquals(0, mapper.delete(other, A));
        onlyDefault(B, other);
        assertEquals("12栋", mapper.listByUser(B).get(0).building);
    }

    @Test
    void foreignEditMustBeForbidden() throws Exception {
        long other = seed(B, "12栋", true);
        int before = db.queryForObject("select count(*) from status_flow where biz_type='ADDRESS' "
                + "and biz_id=? and to_status='DENIED' and operator=?", Integer.class, other, Long.toString(A));
        edit(other, false).andExpect(status().isForbidden()).andExpect(jsonPath("$.code").value(1002));
        assertEquals(before + 1, db.queryForObject("select count(*) from status_flow where biz_type='ADDRESS' "
                + "and biz_id=? and to_status='DENIED' and operator=?", Integer.class, other, Long.toString(A)));
    }

    @Test
    void foreignDeleteMustBeForbidden() throws Exception {
        long other = seed(B, "12栋", false);
        int before = db.queryForObject("select count(*) from status_flow where biz_type='ADDRESS' "
                + "and biz_id=? and to_status='DENIED' and operator=?", Integer.class, other, Long.toString(A));
        remove(other).andExpect(status().isForbidden()).andExpect(jsonPath("$.code").value(1002));
        assertEquals(before + 1, db.queryForObject("select count(*) from status_flow where biz_type='ADDRESS' "
                + "and biz_id=? and to_status='DENIED' and operator=?", Integer.class, other, Long.toString(A)));
    }

    @Test
    void foreignDefaultEditCannotClearEitherUsersDefault() throws Exception {
        long old = seed(A, "10栋", true);
        long other = seed(B, "12栋", true);
        edit(other, true);
        assertAll(() -> onlyDefault(A, old), () -> onlyDefault(B, other));
    }

    @Test
    void newDefaultReplacesOnlyOwnDefault() throws Exception {
        seed(A, "10栋", true);
        long other = seed(B, "11栋", true);
        String response = add(body("12栋", "305", true, ""))
                .andExpect(jsonPath("$.code").value(1)).andReturn().getResponse().getContentAsString();
        onlyDefault(A, json.readTree(response).get("data").asLong());
        onlyDefault(B, other);
    }

    @Test
    void switchDefaultThenDeleteFormerDefault() throws Exception {
        long old = seed(A, "10栋", true);
        long next = seed(A, "11栋", false);
        edit(next, true).andExpect(jsonPath("$.data").value(true));
        onlyDefault(A, next);
        remove(old).andExpect(jsonPath("$.data").value(true));
        onlyDefault(A, next);
        assertEquals(1, mapper.listByUser(A).size());
    }

    @Test
    void defaultCannotBeDeletedBeforeReplacement() throws Exception {
        long old = seed(A, "10栋", true);
        seed(A, "11栋", false);
        remove(old).andExpect(status().isOk()).andExpect(jsonPath("$.code").value(2002));
        onlyDefault(A, old);
        assertEquals(2, mapper.listByUser(A).size());
    }

    @Test
    void failedDefaultInsertRollsBackAllWrites() throws Exception {
        long old = seed(A, "10栋", true);
        probe.failAfter = "insert";
        add(body("12栋", "305", true, "")).andExpect(status().isInternalServerError());
        assertTrue(probe.wrote);
        assertAll(() -> onlyDefault(A, old), () -> assertEquals(1, mapper.listByUser(A).size()));
    }

    @Test
    void failedDefaultEditRollsBackAllWrites() throws Exception {
        long old = seed(A, "10栋", true);
        long target = seed(A, "11栋", false);
        probe.failAfter = "update";
        edit(target, true).andExpect(status().isInternalServerError());
        assertTrue(probe.wrote);
        assertAll(() -> onlyDefault(A, old), () -> assertEquals("11栋",
                db.queryForObject("select building from address where id=?", String.class, target)));
    }
}
