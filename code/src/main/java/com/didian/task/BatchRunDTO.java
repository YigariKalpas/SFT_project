package com.didian.task;

import jakarta.validation.constraints.NotNull;

/** 手动触发批次入参（03 §2.3(13)）。 */
public class BatchRunDTO {
    @NotNull
    public Long stationId;
}
