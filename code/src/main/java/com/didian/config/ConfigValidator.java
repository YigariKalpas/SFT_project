package com.didian.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

/**
 * 配置项 fail-fast 校验（I-03 / #4）。
 *
 * <p>配置值继续通过 {@code @Value} 注入业务组件；本类只做启动期合法性校验，
 * 合法配置修改无需改代码即可生效，非法配置在应用启动时立即失败并给出具体项。</p>
 */
@Component
public class ConfigValidator {

    public ConfigValidator(
            @Value("${didian.dispatch.window-minutes:15}") int windowMinutes,
            @Value("${didian.dispatch.ack-seconds:60}") int ackSeconds,
            @Value("${didian.dispatch.max-reassign:2}") int maxReassign,
            @Value("${didian.dispatch.capacity-score:6}") int capacityScore,
            @Value("${didian.effective-day.min-weight-kg:20}") double minWeightKg,
            @Value("${didian.effective-day.min-count:10}") int minCount,
            @Value("${didian.pay.daily-rate:100.00}") BigDecimal dailyRate,
            @Value("${didian.pay.monthly-max-days:15}") int monthlyMaxDays,
            @Value("${didian.pickup-code.length:6}") int pickupCodeLength,
            @Value("${didian.pickup-code.max-tries:5}") int pickupCodeMaxTries,
            @Value("${didian.pickup-code.lock-minutes:10}") int pickupCodeLockMinutes,
            @Value("${didian.overdue.remind-days:3}") int overdueRemindDays,
            @Value("${didian.overdue.return-days:7}") int overdueReturnDays) {
        require(windowMinutes > 0, "didian.dispatch.window-minutes", windowMinutes);
        require(ackSeconds > 0, "didian.dispatch.ack-seconds", ackSeconds);
        require(maxReassign >= 0, "didian.dispatch.max-reassign", maxReassign);
        require(capacityScore > 0, "didian.dispatch.capacity-score", capacityScore);
        require(minWeightKg > 0, "didian.effective-day.min-weight-kg", minWeightKg);
        require(minCount > 0, "didian.effective-day.min-count", minCount);
        require(dailyRate != null && dailyRate.signum() > 0, "didian.pay.daily-rate", dailyRate);
        require(monthlyMaxDays > 0, "didian.pay.monthly-max-days", monthlyMaxDays);
        require(pickupCodeLength > 0, "didian.pickup-code.length", pickupCodeLength);
        require(pickupCodeMaxTries > 0, "didian.pickup-code.max-tries", pickupCodeMaxTries);
        require(pickupCodeLockMinutes > 0, "didian.pickup-code.lock-minutes", pickupCodeLockMinutes);
        require(overdueRemindDays > 0, "didian.overdue.remind-days", overdueRemindDays);
        require(overdueReturnDays > 0, "didian.overdue.return-days", overdueReturnDays);
        require(overdueReturnDays >= overdueRemindDays,
                "didian.overdue.return-days (须 >= remind-days)", overdueReturnDays);
    }

    private static void require(boolean ok, String key, Object value) {
        if (!ok) {
            throw new IllegalArgumentException("配置项非法: " + key + "=" + value);
        }
    }
}
