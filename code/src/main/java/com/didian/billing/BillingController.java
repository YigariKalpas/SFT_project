package com.didian.billing;

import com.didian.common.BizException;
import com.didian.common.ErrorCode;
import com.didian.common.PageResult;
import com.didian.common.Result;
import com.didian.task.TaskMapper;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;

/**
 * 计价、今日进度、有效日与结算接口（03 §2.3 (20)(21)(26)(27)(28)）。
 * 骨架：quote / today / workdays / settlement 查询与确认均可运行；数据来自种子与任务流水。
 */
@RestController
@RequestMapping("/api")
public class BillingController {

    private final BillingService billing;
    private final WorkdayMapper wm;
    private final SettlementService settlements;
    private final TaskMapper tm;

    @Value("${didian.effective-day.min-weight-kg:20}")
    int thresholdKg = 20;
    @Value("${didian.effective-day.min-count:10}")
    int thresholdCount = 10;
    @Value("${didian.pay.monthly-max-days:15}")
    int maxDays = 15;

    public BillingController(BillingService billing, WorkdayMapper wm,
                             SettlementService settlements, TaskMapper tm) {
        this.billing = billing;
        this.wm = wm;
        this.settlements = settlements;
        this.tm = tm;
    }

    /** (20) 计价试算 */
    @PostMapping("/billing/quote")
    public Result<QuoteVO> quote(@Valid @RequestBody QuoteDTO d) {
        return Result.ok(billing.quote(d));
    }

    /** (26) 今日进度（有效日判定只读视图） */
    @GetMapping("/rider/today")
    public Result<TodayVO> today(@RequestParam long riderId) {
        LocalDate day = LocalDate.now();
        double w = tm.weightOfDay(riderId, day);
        int c = tm.countOfDay(riderId, day);
        TodayVO v = new TodayVO();
        v.weightKg = BigDecimal.valueOf(w);
        v.taskCount = c;
        v.thresholdKg = thresholdKg;
        v.thresholdCount = thresholdCount;
        v.valid = w >= thresholdKg || c >= thresholdCount;
        return Result.ok(v);
    }

    /** (27) 本月有效日列表（按日期范围查询，H2/MySQL 通用；避免 MySQL 专用 DATE_FORMAT）。 */
    @GetMapping("/rider/workdays")
    public Result<WorkdayMonthVO> workdays(@RequestParam long riderId, @RequestParam String month) {
        YearMonth period;
        try {
            period = YearMonth.parse(month);
        } catch (DateTimeParseException ex) {
            throw new BizException(ErrorCode.BAD_PARAM, "月份必须为有效的 yyyy-MM");
        }
        if (period.getYear() <= 0) {
            throw new BizException(ErrorCode.BAD_PARAM, "月份必须为有效的 yyyy-MM");
        }
        LocalDate first = period.atDay(1);
        LocalDate last = period.atEndOfMonth();
        List<Workday> list = wm.listMonth(riderId, first, last);
        int count = wm.countMonth(riderId, first, last);
        List<WorkdayVO> days = new ArrayList<>();
        for (Workday w : list) {
            WorkdayVO v = new WorkdayVO();
            v.day = w.day;
            v.totalWeightKg = w.totalWeightKg;
            v.taskCount = w.taskCount;
            days.add(v);
        }
        WorkdayMonthVO m = new WorkdayMonthVO();
        m.month = month;
        m.validDays = Math.min(count, maxDays);
        m.capped = count >= maxDays;
        m.days = days;
        return Result.ok(m);
    }

    /** (21) 我的月度补助列表 */
    @GetMapping("/settlement/mine")
    public Result<PageResult<SettlementVO>> settlementMine(@RequestParam long riderId) {
        return Result.ok(settlements.listMine(riderId));
    }

    /** (28) 月度补助查询（不存在时按有效日计算并幂等落库） */
    @GetMapping("/settlement/{month}")
    public Result<SettlementVO> settlementMonth(@PathVariable String month, @RequestParam long riderId) {
        return Result.ok(settlements.getMonth(riderId, month));
    }

    /** (21) 骑手确认结算单：PENDING_CONFIRM → SETTLED */
    @PostMapping("/settlement/{id}/confirm")
    public Result<SettlementVO> settlementConfirm(@PathVariable long id, @RequestParam long riderId) {
        return Result.ok(settlements.confirm(id, riderId));
    }
}
