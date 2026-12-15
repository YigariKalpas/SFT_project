package com.didian.task;

import jakarta.validation.constraints.Size;

/** 任务操作入参（取消 / 拒接 / 改派等）：reason 可选。 */
public class TaskActionDTO {
    @Size(max = 255)
    public String reason;
}
