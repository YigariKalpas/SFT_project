package com.didian.billing;

import java.util.List;

/** 本月有效日出参（03 §2.3(27)）：month / validDays / capped / days。 */
public class WorkdayMonthVO {
    public String month;
    public int validDays;
    public boolean capped;
    public List<WorkdayVO> days;
}
