package com.campus.trade.model;

/** 订单状态：待确认、已完成、已取消 */
public enum OrderStatus {
    PENDING("待卖家确认"), DONE("已完成"), CANCELLED("已取消");

    private final String label;
    OrderStatus(String label) { this.label = label; }
    public String getLabel() { return label; }

    public boolean canTransitionTo(OrderStatus next) {
        if (this == PENDING) return next == DONE || next == CANCELLED;
        return false;  // 终态
    }
}
