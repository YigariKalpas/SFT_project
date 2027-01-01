package com.didian.task;

import com.didian.common.PageResult;
import com.didian.common.Result;
import com.didian.user.CurrentUser;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;

/**
 * 任务与订单接口（03 §2.3 (6)–(12)）。
 * 骨架已保留 (8)(9) 与冒烟兼容的 /api/task/batch/run；其余为正式签名 + TODO 占位。
 */
@RestController
@RequestMapping("/api/task")
public class TaskController {

    private final DispatchService dispatch;
    private final TaskService svc;
    private final CurrentUser current;

    public TaskController(DispatchService dispatch, TaskService svc, CurrentUser current) {
        this.dispatch = dispatch;
        this.svc = svc;
        this.current = current;
    }

    /** (6) 发布代取任务 */
    @PostMapping
    public Result<TaskVO> publish(@Valid @RequestBody TaskPublishDTO p) {
        // 学生身份来自 Token（I-10）；骨架传 0，由 TaskService 抛 TODO
        return Result.ok(svc.publish(0L, p));
    }

    /** (7) 骑手派发清单（riderId 骨架暂可显式传；I-10 后改由 Token 解析） */
    @GetMapping("/dispatched")
    public Result<PageResult<TaskVO>> dispatched(@RequestParam(required = false) String status,
                                                 @RequestParam(required = false) Long batchId,
                                                 @RequestParam(required = false) Long riderId) {
        return Result.ok(svc.dispatched(riderId == null ? 0L : riderId, status, batchId));
    }

    /** (8) 确认接单（条件更新：本人 + 未超时） */
    @PostMapping("/{id}/ack")
    public Result<Boolean> ack(@PathVariable long id, @RequestParam long riderId) {
        return Result.ok(dispatch.ack(id, riderId));
    }

    /** (9) 拒接 */
    @PostMapping("/{id}/reject")
    public Result<Boolean> reject(@PathVariable long id, @RequestBody(required = false) TaskActionDTO body) {
        dispatch.reject(id);
        return Result.ok(true);
    }

    /** (10) 我的任务 / 进行中 */
    @GetMapping("/mine")
    public Result<PageResult<TaskVO>> mine(@RequestParam(required = false) String status) {
        return Result.ok(svc.mine(0L, status));
    }

    /** (11) 出发 */
    @PostMapping("/{id}/start")
    public Result<String> start(@PathVariable long id) {
        return Result.ok(svc.start(id, 0L));
    }

    /** (11) 送达 */
    @PostMapping("/{id}/delivered")
    public Result<String> delivered(@PathVariable long id) {
        return Result.ok(svc.delivered(id, 0L));
    }

    /** (11) 学生确认收到 */
    @PostMapping("/{id}/confirm")
    public Result<String> confirm(@PathVariable long id) {
        return Result.ok(svc.confirm(id, 0L));
    }

    /** (12) 取消 */
    @PostMapping("/{id}/cancel")
    public Result<Boolean> cancel(@PathVariable long id, @RequestBody(required = false) TaskActionDTO body) {
        return Result.ok(svc.cancel(id, body));
    }

    /** (12) 改派（站长调配 / 人工调度） */
    @PostMapping("/{id}/reassign")
    public Result<Boolean> reassign(@PathVariable long id, @RequestBody(required = false) TaskActionDTO body) {
        return Result.ok(svc.reassign(id, body));
    }

    /** 兼容别名（I-00 冒烟脚本使用）：正式接口为 POST /api/batch/run（03 §2.3(13)），I-05 后移除 */
    @PostMapping("/batch/run")
    public Result<Object> runCompat(@RequestParam long stationId) {
        current.require("STATION", "ADMIN");
        return Result.ok(dispatch.run(stationId, DispatchService.windowOf(LocalDateTime.now())));
    }
}
