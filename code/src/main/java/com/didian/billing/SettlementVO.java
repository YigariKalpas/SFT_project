package com.didian.billing;

import java.math.BigDecimal;

/** 月度补助出参（03 §2.3(28)、04 §5.2）。 */
public class SettlementVO {
    public Long id;
    public String month;
    public int validDays;
    public BigDecimal dailyRate;
    public BigDecimal totalAmount;
    public boolean capped;
    public String status;

    public static SettlementVO of(Settlement s) {
        SettlementVO v = new SettlementVO();
        if (s != null) {
            v.id = s.id;
            v.month = s.month;
            v.validDays = s.validDays;
            v.dailyRate = s.dailyRate;
            v.totalAmount = s.totalAmount;
            v.capped = s.capped;
            v.status = s.status;
        }
        return v;
    }
}
