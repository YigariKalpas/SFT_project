package com.didian.task;

import com.didian.common.BizException;
import com.didian.common.ErrorCode;
import com.didian.common.PageResult;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 任务与订单业务骨架（03 §2.3(6)–(12)）。
 * 每个方法保留正式签名与事务边界，内部实现标注 TODO 对应 Issue；状态迁移必须走条件更新（见 04 §5.1）。
 */
@Service
public class TaskService {

    private final TaskMapper tm;
    private final DispatchService dispatch;

    public TaskService(TaskMapper tm, DispatchService dispatch) {
        this.tm = tm;
        this.dispatch = dispatch;
    }

    /** (6) 发布代取任务：校验可代取包裹 + 五档试算 + 落库（同事务）。 */
    @Transactional
    public TaskVO publish(long studentId, TaskPublishDTO d) {
        throw new BizException(ErrorCode.SYSTEM_ERROR, "TODO(I-30): 发布代取（可代取校验 + 试算 + 落库）");
    }

    /** (7) 骑手派发清单。 */
    public PageResult<TaskVO> dispatched(long riderId, String status, Long batchId) {
        throw new BizException(ErrorCode.SYSTEM_ERROR, "TODO(I-37): 骑手派发清单");
    }

    /** (10) 我的任务 / 进行中。 */
    public PageResult<TaskVO> mine(long userId, String status) {
        throw new BizException(ErrorCode.SYSTEM_ERROR, "TODO(I-37): 我的任务列表");
    }

    /** (11) 出发：ACCEPTED → DELIVERING。 */
    @Transactional
    public String start(long id, long riderId) {
        throw new BizException(ErrorCode.SYSTEM_ERROR, "TODO(I-35): 出发（ACCEPTED→DELIVERING，条件更新）");
    }

    /** (11) 送达：DELIVERING → DELIVERED。 */
    @Transactional
    public String delivered(long id, long riderId) {
        throw new BizException(ErrorCode.SYSTEM_ERROR, "TODO(I-35): 送达（DELIVERING→DELIVERED，条件更新）");
    }

    /** (11) 学生确认：DELIVERED → DONE（超过 24h 自动确认由 I-35 定时补）。 */
    @Transactional
    public String confirm(long id, long studentId) {
        throw new BizException(ErrorCode.SYSTEM_ERROR, "TODO(I-35): 确认收到（DELIVERED→DONE，触发有效日统计）");
    }

    /** (12) 取消：待派发免费取消；已接单需站长同意（I-36）。 */
    @Transactional
    public boolean cancel(long id, TaskActionDTO d) {
        throw new BizException(ErrorCode.SYSTEM_ERROR, "TODO(I-36): 取消任务");
    }

    /** (12) 站长改派 / 人工调度（I-34）。 */
    @Transactional
    public boolean reassign(long id, TaskActionDTO d) {
        throw new BizException(ErrorCode.SYSTEM_ERROR, "TODO(I-34): 改派任务");
    }
}
