package com.didian.billing;

import java.math.BigDecimal;

/** 计价试算出参（04 §5.2）：命中的档位与价格（3/5/6/8/10 之一）。 */
public class QuoteVO {
    public int tierNo;
    public BigDecimal price;
}
