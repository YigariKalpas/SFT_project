package com.didian.billing;

import com.didian.common.BizException;
import com.didian.common.ErrorCode;
import com.didian.common.PageResult;
import com.didian.user.RiderMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.YearMonth;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;

/**
 * 月度补助服务：有效日 × 日薪（100 元），月上限 15 天；唯一键 (rider_id, month) 幂等（04 §5.1）。
 */
@Service
public class SettlementService {
    private static final Logger log = LoggerFactory.getLogger(SettlementService.class);

    private final SettlementMapper sm;
    private final RiderMapper riders;

    @Value("${didian.pay.daily-rate:100.00}")
    BigDecimal daily = BigDecimal.valueOf(100);
    @Value("${didian.pay.monthly-max-days:15}")
    int maxDays = 15;

    public SettlementService(SettlementMapper s, RiderMapper riders) {
        this.sm = s;
        this.riders = riders;
    }

    private YearMonth validate(long riderId, String month) {
        if (riderId <= 0) throw new BizException(ErrorCode.BAD_PARAM, "骑手 ID 无效");
        if (month != null && month.matches("[0-9]{4}-[0-9]{2}")) {
            try {
                YearMonth period = YearMonth.parse(month);
                if (period.getYear() > 0) return period;
            } catch (DateTimeParseException ignored) {
                // 格式和取值错误统一返回 1101。
            }
        }
        throw new BizException(ErrorCode.BAD_PARAM, "月份必须为有效的 yyyy-MM");
    }

    private Settlement calculate(long riderId, YearMonth period) {
        int count = sm.countValidDays(riderId, period.atDay(1), period.atEndOfMonth());
        int days = Math.min(count, maxDays);
        Settlement s = new Settlement();
        s.riderId = riderId;
        s.month = period.toString();
        s.validDays = days;
        s.dailyRate = daily;
        s.totalAmount = daily.multiply(BigDecimal.valueOf(days));
        s.capped = count >= maxDays;
        s.status = "PENDING_CONFIRM";
        return s;
    }

    /** TC-B-06：任务重跑返回既有单，不覆盖已确认或争议中的单据。 */
    @Transactional
    public Settlement generate(long riderId, String month) {
        return getOrCreate(riderId, month, false);
    }

    /** 08 §8：仅显式生成请求对重复单提示 4001。 */
    @Transactional
    public Settlement generateExplicitly(long riderId, String month) {
        return getOrCreate(riderId, month, true);
    }

    private Settlement getOrCreate(long riderId, String month, boolean explicit) {
        YearMonth period = validate(riderId, month);
        Settlement result = sm.byRiderMonth(riderId, month);
        boolean created = false;
        if (result == null) {
            created = sm.insertIfAbsent(calculate(riderId, period)) == 1;
            result = sm.currentMonth(riderId, month);
            if (result == null) throw new BizException(ErrorCode.SYSTEM_ERROR, "月度补助写入失败");
        }
        if (explicit && !created) {
            throw new BizException(ErrorCode.DUP_SETTLEMENT, "本期结算单已生成，请查看既有单");
        }
        return result;
    }

    /** (28) 月度补助查询：不存在时按有效日计算并用唯一键幂等落库。 */
    @Transactional
    public SettlementVO getMonth(long riderId, String month) {
        return SettlementVO.of(getOrCreate(riderId, month, false));
    }

    /** (21) 我的结算单列表。 */
    public PageResult<SettlementVO> listMine(long riderId) {
        List<Settlement> list = sm.listByRider(riderId);
        List<SettlementVO> out = new ArrayList<>();
        for (Settlement s : list) out.add(SettlementVO.of(s));
        return PageResult.of(out.size(), out);
    }

    /** (21) 骑手确认结算单：PENDING_CONFIRM → SETTLED（条件更新）。 */
    @Transactional
    public SettlementVO confirm(long id, long riderId) {
        Settlement s = sm.byId(id);
        if (s == null) throw new BizException(ErrorCode.STATE_NOT_ALLOWED, "结算单不存在");
        if (s.riderId != riderId) throw new BizException(ErrorCode.NO_PERMISSION, "只能确认本人结算单");
        if (!"PENDING_CONFIRM".equals(s.status)) {
            throw new BizException(ErrorCode.STATE_NOT_ALLOWED, "状态不允许确认");
        }
        Settlement expected = calculate(riderId, validate(riderId, s.month));
        if (s.validDays != expected.validDays || s.totalAmount.compareTo(expected.totalAmount) != 0
                || s.dailyRate.compareTo(expected.dailyRate) != 0 || s.capped != expected.capped) {
            log.warn("结算单与有效日明细不一致，已阻止确认 settlementId={} month={}", id, s.month);
            throw new BizException(ErrorCode.STATE_NOT_ALLOWED, "有效日明细与月度汇总不一致，请先复核");
        }
        if (sm.confirm(id, riderId) == 0) {
            throw new BizException(ErrorCode.STATE_NOT_ALLOWED, "结算单不存在或状态不允许确认");
        }
        // 审计 operator 统一为登录用户 ID（CN-053）；过渡期 (21)/(28) 仍传 riderId，需由档案映射到 user_id。
        Long riderUserId = riders.userIdOf(riderId);
        if (riderUserId == null) {
            throw new BizException(ErrorCode.STATE_NOT_ALLOWED, "骑手档案不存在，无法确认结算单");
        }
        sm.auditConfirmation(id, Long.toString(riderUserId));
        return SettlementVO.of(sm.byId(id));
    }
}
