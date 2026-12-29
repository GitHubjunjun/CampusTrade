package com.campus.trade.service;

import java.math.BigDecimal;

/** 手续费策略接口：封装交易手续费计算规则，支持替换计费策略而不修改订单流程 */
public interface FeeStrategy {
    /** 根据订单金额计算手续费（不足一分免掉，向下取整到分） */
    BigDecimal feeOf(BigDecimal amount);
}
