package com.didian.billing;

import java.math.BigDecimal;

/** 今日进度出参（03 §2.3(26)、04 §5.2）：weightKg / taskCount / thresholdKg / thresholdCount / valid。 */
public class TodayVO {
    public BigDecimal weightKg;
    public int taskCount;
    public int thresholdKg;
    public int thresholdCount;
    public boolean valid;
}
