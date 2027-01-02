package com.didian.task;

import com.didian.common.PageResult;
import com.didian.common.Result;
import com.didian.user.CurrentUser;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;

/** 批次与派发接口（03 §2.3 (13)(14)）：A 端接管的 I-31 最小实现（CN-055）。 */
@RestController
@RequestMapping("/api/batch")
public class BatchController {

    private final DispatchService dispatch;
    private final CurrentUser current;

    public BatchController(DispatchService dispatch, CurrentUser current) {
        this.dispatch = dispatch;
        this.current = current;
    }

    /** (13) 手动触发一次批次：仅站长/管理员；与定时共用 (station_id, window_start) 唯一键幂等 */
    @PostMapping("/run")
    public Result<Map<String, Object>> run(@Valid @RequestBody BatchRunDTO b) {
        current.require("STATION", "ADMIN");
        Batch batch = dispatch.run(b.stationId, DispatchService.windowOf(LocalDateTime.now()));
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("batchId", batch.id);
        m.put("taskCount", batch.taskCount);
        m.put("dispatched", batch.taskCount);
        return Result.ok(m);
    }

    /** (14) 批次列表 */
    @GetMapping
    public Result<PageResult<Batch>> list(@RequestParam long stationId,
                                          @RequestParam(required = false) String date) {
        current.require("STATION", "ADMIN");
        return Result.ok(dispatch.listBatches(stationId, date));
    }

    /** (14) 批次详情 */
    @GetMapping("/{id}")
    public Result<Batch> detail(@PathVariable long id) {
        current.require("STATION", "ADMIN");
        return Result.ok(dispatch.detail(id));
    }
}
