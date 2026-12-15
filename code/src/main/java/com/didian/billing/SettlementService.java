package com.didian.billing;

import com.didian.common.BizException;
import com.didian.common.ErrorCode;
import com.didian.common.PageResult;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/**
 * 月度补助服务：有效日 × 日薪（100 元），月上限 15 天；唯一键 (rider_id, month) 幂等（04 §5.1）。
 */
@Service
public class SettlementService {

    private final WorkdayMapper wm;
    private final SettlementMapper sm;

    @Value("${didian.pay.daily-rate:100.00}")
    BigDecimal daily = BigDecimal.valueOf(100);
    @Value("${didian.pay.monthly-max-days:15}")
    int maxDays = 15;

    public SettlementService(WorkdayMapper w, SettlementMapper s) {
        this.wm = w;
        this.sm = s;
    }

    /** 计算（不落库）：validDays = min(当月有效日, 15)，total = validDays × 日薪，capped = 月有效日≥15。 */
    @Transactional
    public Settlement generate(long riderId, String month) {
        int count = wm.countMonth(riderId, month);
        int days = Math.min(count, maxDays);
        Settlement s = new Settlement();
        s.riderId = riderId;
        s.month = month;
        s.validDays = days;
        s.dailyRate = daily;
        s.totalAmount = daily.multiply(BigDecimal.valueOf(days));
        s.capped = count >= maxDays;
        s.status = "PENDING_CONFIRM";
        return s;
    }

    /** (28) 月度补助查询：不存在时按有效日计算并用唯一键幂等落库。 */
    @Transactional
    public SettlementVO getMonth(long riderId, String month) {
        Settlement s = sm.byRiderMonth(riderId, month);
        if (s == null) {
            Settlement calc = generate(riderId, month);
            sm.insertIfAbsent(calc);
            s = sm.byRiderMonth(riderId, month);
        }
        return SettlementVO.of(s);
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
        if (sm.confirm(id, riderId) == 0) {
            throw new BizException(ErrorCode.STATE_NOT_ALLOWED, "结算单不存在或状态不允许确认");
        }
        return SettlementVO.of(sm.byId(id));
    }
}
