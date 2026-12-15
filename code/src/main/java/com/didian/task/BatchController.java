package com.didian.task;

import com.didian.common.BizException;
import com.didian.common.ErrorCode;
import com.didian.common.PageResult;
import com.didian.common.Result;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;

/** 批次与派发接口（03 §2.3 (13)(14)）：手动触发与查询。定时入口在 ScheduleTasks（I-31）。 */
@RestController
@RequestMapping("/api/batch")
public class BatchController {

    private final DispatchService dispatch;
    private final TaskMapper tm;

    public BatchController(DispatchService dispatch, TaskMapper tm) {
        this.dispatch = dispatch;
        this.tm = tm;
    }

    /** (13) 手动触发一次批次：仅站长/运营；与定时共用 (station_id, window_start) 唯一键幂等 */
    @PostMapping("/run")
    public Result<Object> run(@Valid @RequestBody BatchRunDTO b) {
        return Result.ok(dispatch.run(b.stationId, LocalDateTime.now().withSecond(0).withNano(0)));
    }

    /** (14) 批次列表 */
    @GetMapping
    public Result<PageResult<Batch>> list(@RequestParam long stationId,
                                          @RequestParam(required = false) String date) {
        throw new BizException(ErrorCode.SYSTEM_ERROR, "TODO(I-31): 批次列表");
    }

    /** (14) 批次详情 */
    @GetMapping("/{id}")
    public Result<Batch> detail(@PathVariable long id) {
        throw new BizException(ErrorCode.SYSTEM_ERROR, "TODO(I-31): 批次详情");
    }
}
