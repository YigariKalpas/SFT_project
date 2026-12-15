package com.didian.billing;

import java.math.BigDecimal;
import java.time.LocalDate;

/** 有效工作日条目出参（04 §5.2：day / totalWeightKg / taskCount）。 */
public class WorkdayVO {
    public LocalDate day;
    public BigDecimal totalWeightKg;
    public int taskCount;
}
