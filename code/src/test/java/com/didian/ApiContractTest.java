package com.didian;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * 接口约束冒烟（08 接口约束规约）：
 *  - 校验失败 → HTTP 400 + code 1101；
 *  - TODO 占位方法 → HTTP 500 + code 5000，不暴露堆栈；
 *  - 五档试算按 件型 × 距离 × 易损 命中正确价格。
 */
@SpringBootTest
@AutoConfigureMockMvc
class ApiContractTest {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private ObjectMapper json;

    private String studentToken() throws Exception {
        String body = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"student1\",\"password\":\"Dd#123456\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(1))
                .andReturn().getResponse().getContentAsString();
        return json.readTree(body).at("/data/token").asText();
    }

    @Test
    void validationErrorReturns1101() throws Exception {
        mvc.perform(post("/api/task").header("Authorization", "Bearer " + studentToken())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"stationId\":1,\"waybillTail\":\"7890\",\"pickupCode\":\"12ab\",\"building\":\"12栋\",\"room\":\"305\",\"sizeTier\":\"M\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(1101))
                .andExpect(jsonPath("$.data").doesNotExist());
    }

    @Test
    void todoPlaceholderReturns5000WithoutStack() throws Exception {
        mvc.perform(post("/api/task").header("Authorization", "Bearer " + studentToken())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"stationId\":1,\"waybillTail\":\"7890\",\"pickupCode\":\"204815\",\"building\":\"12栋\",\"room\":\"305\",\"sizeTier\":\"M\"}"))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.code").value(5000))
                .andExpect(jsonPath("$.msg").value("TODO(I-30): 发布代取（可代取校验 + 试算 + 落库）"));
    }

    @Test
    void quoteMatchesFiveTiers() throws Exception {
        assertQuote("M", "WITHIN_1KM", false, 1, 3.00);
        assertQuote("M", "CROSS_CAMPUS", false, 2, 5.00);
        assertQuote("L", "WITHIN_1KM", false, 3, 6.00);
        assertQuote("L", "CROSS_CAMPUS", false, 4, 8.00);
        assertQuote("F", "CROSS_CAMPUS", true, 5, 10.00);
    }

    private void assertQuote(String size, String distance, boolean fragile, int expectedTierNo, double expectedPrice) throws Exception {
        String body = "{\"stationId\":1,\"sizeTier\":\"" + size + "\",\"distanceTier\":\"" + distance
                + "\",\"fragile\":" + fragile + "}";
        mvc.perform(post("/api/billing/quote").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(1))
                .andExpect(jsonPath("$.data.tierNo").value(expectedTierNo))
                .andExpect(jsonPath("$.data.price").value(expectedPrice));
    }
}
