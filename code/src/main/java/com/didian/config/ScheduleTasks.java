package com.didian.config;

import com.didian.billing.SettlementService;
import com.didian.billing.WorkdayBatchService;
import com.didian.station.Station;
import com.didian.station.StationMapper;
import com.didian.task.DispatchService;
import com.didian.user.RiderMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.List;

/**
 * 定时任务入口（04 §5.3）。由 didian.schedule.enabled 控制开关（主配置默认 true；测试 profile 不启用，避免干扰测试）。
 *   派发批次  每 15 分钟          → I-31 DispatchService.run(各站点)
 *   滞留扫描  每日 02:00          → I-25 ParcelService.overdue/return
 *   有效日判定 每日 23:59         → I-41 WorkdayBatchService.judgeBatch（当前用 ACTIVE 骑手名单；B 的 I-35 名单后续替换）
 *   月度补助  次月 1 日 00:10     → I-42 SettlementService.generate
 */
@Component
@ConditionalOnProperty(prefix = "didian.schedule", name = "enabled", havingValue = "true")
public class ScheduleTasks {

    private static final Logger log = LoggerFactory.getLogger(ScheduleTasks.class);
    private final WorkdayBatchService workdayBatch;
    private final RiderMapper riders;
    private final SettlementService settlements;
    private final DispatchService dispatch;
    private final StationMapper stations;

    public ScheduleTasks(WorkdayBatchService workdayBatch, RiderMapper riders, SettlementService settlements,
                         DispatchService dispatch, StationMapper stations) {
        this.workdayBatch = workdayBatch;
        this.riders = riders;
        this.settlements = settlements;
        this.dispatch = dispatch;
        this.stations = stations;
    }

    @Scheduled(cron = "0 */15 * * * ?")
    public void dispatchBatch() {
        LocalDateTime windowStart = DispatchService.windowOf(LocalDateTime.now());
        for (Station station : stations.listAll()) {
            try {
                dispatch.run(station.id, windowStart);
            } catch (RuntimeException ex) {
                log.error("派发批次失败 stationId={} windowStart={}", station.id, windowStart, ex);
            }
        }
    }

    @Scheduled(cron = "0 0 2 * * ?")
    public void overdueScan() {
        log.info("[skeleton] TODO(I-25): 滞留扫描调度入口（3 天催取 / 7 天退回）");
    }

    @Scheduled(cron = "0 59 23 * * ?")
    public void judgeWorkday() {
        LocalDate today = LocalDate.now();
        try {
            List<WorkdayBatchService.Failure> failures = workdayBatch.judgeBatch(riders.activeIds(), today);
            if (!failures.isEmpty()) {
                log.warn("有效日批量核定完成但存在失败 day={} failures={}", today, failures.size());
            } else {
                log.info("有效日批量核定完成 day={}", today);
            }
        } catch (RuntimeException ex) {
            // 系统错误由 WorkdayBatchService 记录并中止本次批次；保留已提交骑手，等待下次重试。
            log.error("有效日批量核定中止 day={}", today, ex);
        }
    }

    @Scheduled(cron = "0 10 0 1 * ?")
    public void generateSettlement() {
        String month = YearMonth.now().minusMonths(1).toString();
        List<Long> riderIds = riders.activeIds();
        int processed = 0;
        int failed = 0;
        for (Long riderId : riderIds) {
            try {
                // 自动生成名单=全部 ACTIVE 骑手；零有效日也生成 0 元 PENDING_CONFIRM，与 (28) 按需生成口径一致。
                settlements.generate(riderId, month);
                processed++;
            } catch (RuntimeException ex) {
                failed++;
                log.warn("月度补助生成失败 month={} riderId={}", month, riderId, ex);
            }
        }
        log.info("月度补助生成完成 month={} total={} processed={} failed={}", month, riderIds.size(), processed, failed);
    }
}
