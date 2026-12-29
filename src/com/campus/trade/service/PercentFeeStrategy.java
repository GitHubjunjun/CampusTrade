package com.campus.trade.service;

import java.math.BigDecimal;
import java.math.RoundingMode;

/** 百分比手续费策略：按费率计费（默认0.6%），不足一分免掉 */
public class PercentFeeStrategy implements FeeStrategy {
    public static final BigDecimal DEFAULT_RATE = new BigDecimal("0.006");
    private final BigDecimal rate;

    public PercentFeeStrategy() { this(DEFAULT_RATE); }
    public PercentFeeStrategy(BigDecimal rate) { this.rate = rate; }

    @Override
    public BigDecimal feeOf(BigDecimal amount) {
        if (amount == null) return BigDecimal.ZERO.setScale(2);
        return amount.multiply(rate).setScale(2, RoundingMode.DOWN);
    }
}
