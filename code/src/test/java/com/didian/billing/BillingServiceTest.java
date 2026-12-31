package com.didian.billing;

import com.didian.common.BizException;
import com.didian.common.ErrorCode;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** 五档标准样例由 ApiContractTest.quoteMatchesFiveTiers 覆盖。站点 2 的临时配置随测试回滚。 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class BillingServiceTest {
    @Autowired BillingService billing;
    @Autowired PricingRuleMapper rules;
    @Autowired JdbcTemplate db;
    @Autowired MockMvc mvc;

    private QuoteDTO near(long station, String size) {
        QuoteDTO input = new QuoteDTO();
        input.stationId = station;
        input.sizeTier = size;
        input.distanceTier = "WITHIN_1KM";
        input.fragile = "F".equals(size);
        return input;
    }

    private void assertNoMatch(QuoteDTO input) {
        BizException error = assertThrows(BizException.class, () -> billing.quote(input));
        assertEquals(ErrorCode.BAD_PARAM, error.code);
    }

    // 使用数据库时钟，避免 JVM 时区差异。
    private void addRule(int startDays, Integer endDays, BigDecimal price) {
        db.update("""
                insert into pricing_rule
                (station_id, tier_no, tier_price, cond_size, cond_distance, cond_fragile,
                 effective_from, effective_to)
                values (2, 1, ?, 'M', 'WITHIN_1KM', 0,
                        dateadd('DAY', ?, current_timestamp), dateadd('DAY', ?, current_timestamp))
                """, price, startDays, endDays);
    }

    @Test
    void fragileAnyDistanceAlsoCoversNearby() {
        QuoteVO result = billing.quote(near(1, "F"));
        assertEquals(5, result.tierNo);
        assertEquals(new BigDecimal("10.00"), result.price);
    }

    @Test
    void existingRulesButNoMatchingSize() {
        addRule(-1, 1, new BigDecimal("3.00"));
        assertNoMatch(near(2, "L"));
    }

    @Test
    void unknownStationDoesNotFallBackToDefault() {
        assertNoMatch(near(999999, "M"));
    }

    @Test
    void stationWithoutRulesCannotUseStationOnePrices() throws Exception {
        mvc.perform(post("/api/billing/quote").contentType("application/json")
                        .content("""
                                {"stationId":2,"sizeTier":"M","distanceTier":"WITHIN_1KM","fragile":false}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(1101))
                .andExpect(jsonPath("$.data").doesNotExist());
    }

    @ParameterizedTest
    @CsvSource({"S,WITHIN_1KM", "M,ANY", "M,UNKNOWN"})
    void rejectsInvalidRequestEnums(String size, String distance) throws Exception {
        mvc.perform(post("/api/billing/quote").contentType("application/json")
                        .content("""
                                {"stationId":1,"sizeTier":"%s","distanceTier":"%s","fragile":false}
                                """.formatted(size, distance)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(1101))
                .andExpect(jsonPath("$.msg").value(org.hamcrest.Matchers.startsWith(
                        "S".equals(size) ? "sizeTier" : "distanceTier")));
    }

    @Test
    void onlyNewRuleIsActiveAtHandover() {
        LocalDateTime handover = LocalDateTime.of(2026, 12, 20, 12, 0);
        db.update("""
                insert into pricing_rule
                (station_id, tier_no, tier_price, cond_size, cond_distance, cond_fragile,
                 effective_from, effective_to)
                values (2, 1, 3.00, 'M', 'WITHIN_1KM', 0, ?, ?),
                       (2, 2, 5.00, 'M', 'CROSS_CAMPUS', 0, ?, null)
                """, handover.minusDays(1), handover, handover);
        assertEquals(List.of(1), rules.listActiveAt(2, handover.minusSeconds(1)).stream()
                .map(rule -> rule.tierNo).toList());
        assertEquals(List.of(2), rules.listActiveAt(2, handover).stream()
                .map(rule -> rule.tierNo).toList());
    }

    @Test
    void futureRuleIsNotYetActive() {
        addRule(1, 2, new BigDecimal("3.00"));
        assertNoMatch(near(2, "M"));
    }

    @Test
    void expiredRuleIsNotActive() {
        addRule(-2, -1, new BigDecimal("3.00"));
        assertNoMatch(near(2, "M"));
    }

    @ParameterizedTest
    @org.junit.jupiter.params.provider.NullSource
    @ValueSource(ints = 1)
    void activeRuleWithOrWithoutEnd(Integer endDays) {
        addRule(-1, endDays, new BigDecimal("3.00"));
        QuoteVO result = billing.quote(near(2, "M"));
        assertEquals(1, result.tierNo);
        assertEquals(new BigDecimal("3.00"), result.price);
    }

    @ParameterizedTest
    @ValueSource(strings = {"0.00", "3.50", "11.00"})
    void rejectsPriceOutsideFiveAllowedValues(BigDecimal price) {
        addRule(-1, 1, price);
        BizException error = assertThrows(BizException.class, () -> billing.quote(near(2, "M")));
        assertEquals(1101, error.code);
    }

    @Test
    void invalidConfiguredPriceReturns400And1101() throws Exception {
        addRule(-1, 1, new BigDecimal("3.50"));
        mvc.perform(post("/api/billing/quote").contentType("application/json")
                        .content("""
                                {"stationId":2,"sizeTier":"M","distanceTier":"WITHIN_1KM","fragile":false}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(1101))
                .andExpect(jsonPath("$.msg").value(org.hamcrest.Matchers.containsString("配置错误")))
                .andExpect(jsonPath("$.data").doesNotExist());
    }

    @Test
    void databaseRejectsNullPrice() {
        assertThrows(DataIntegrityViolationException.class, () -> addRule(-1, 1, null));
    }

    @Test
    void missingPriceMustNotBecomeFreeDelivery() {
        // NOT NULL 使该异常行无法落库，仅在此处替换数据来源，执行真实 quote 逻辑。
        PricingRule rule = new PricingRule();
        rule.tierNo = 1;
        rule.stationId = 2L;
        rule.condSize = "M";
        rule.condDistance = "WITHIN_1KM";
        BillingService service = new BillingService((station, at) -> List.of(rule));
        BizException error = assertThrows(BizException.class, () -> service.quote(near(2, "M")));
        assertEquals(1101, error.code);
    }
}
