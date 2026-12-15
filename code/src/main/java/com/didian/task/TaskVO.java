package com.didian.task;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** 任务出参（04 §5.2）。 */
public class TaskVO {
    public Long id;
    public String status;
    public String riderName;
    public BigDecimal price;
    public LocalDateTime ackDeadline;
    public String building;
    public String room;
    public String sizeTier;
}
