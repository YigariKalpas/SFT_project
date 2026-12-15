package com.didian.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

/**
 * 定时任务入口骨架（04 §5.3）：当前只打印 TODO 日志，具体业务由对应 Issue 实现。
 * 由 didian.schedule.enabled 控制开关（主配置默认 true；测试 profile 不启用，避免干扰测试）。
 *   派发批次  每 15 分钟          → I-31 DispatchService.run(各站点)
 *   滞留扫描  每日 02:00          → I-25 ParcelService.overdue/return
 *   有效日判定 每日 23:59         → I-41 WorkdayService.judge
 *   月度补助  次月 1 日 00:10     → I-42 SettlementService.generate
 */
@Component
@ConditionalOnProperty(prefix = "didian.schedule", name = "enabled", havingValue = "true")
public class ScheduleTasks {

    private static final Logger log = LoggerFactory.getLogger(ScheduleTasks.class);

    @Scheduled(cron = "0 */15 * * * ?")
    public void dispatchBatch() {
        log.info("[skeleton] TODO(I-31): 15 分钟派发批次调度入口 @{}", LocalDateTime.now());
    }

    @Scheduled(cron = "0 0 2 * * ?")
    public void overdueScan() {
        log.info("[skeleton] TODO(I-25): 滞留扫描调度入口（3 天催取 / 7 天退回）");
    }

    @Scheduled(cron = "0 59 23 * * ?")
    public void judgeWorkday() {
        log.info("[skeleton] TODO(I-41): 23:59 有效工作日判定调度入口");
    }

    @Scheduled(cron = "0 10 0 1 * ?")
    public void generateSettlement() {
        log.info("[skeleton] TODO(I-42): 次月 1 日 00:10 月度补助调度入口");
    }
}
