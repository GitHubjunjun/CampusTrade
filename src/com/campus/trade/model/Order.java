package com.campus.trade.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** 订单实体 */
public class Order {
    private long orderId;
    private String orderNo;
    private long buyerId;
    private long sellerId;
    private long productId;
    private int quantity;
    private BigDecimal amount;
    private BigDecimal fee = BigDecimal.ZERO; // 平台手续费0.6%
    private OrderStatus status;
    private LocalDateTime createTime;
    private LocalDateTime finishTime;

    public Order() { this.amount = BigDecimal.ZERO; this.status = OrderStatus.PENDING; }

    public Order(String orderNo, long buyerId, long sellerId, long productId,
                 int quantity, BigDecimal amount) {
        this.orderNo = orderNo;
        this.buyerId = buyerId;
        this.sellerId = sellerId;
        this.productId = productId;
        this.quantity = quantity;
        this.amount = amount;
        this.status = OrderStatus.PENDING;
    }

    public long getOrderId() { return orderId; }
    public void setOrderId(long orderId) { this.orderId = orderId; }
    public String getOrderNo() { return orderNo; }
    public void setOrderNo(String orderNo) { this.orderNo = orderNo; }
    public long getBuyerId() { return buyerId; }
    public void setBuyerId(long buyerId) { this.buyerId = buyerId; }
    public long getSellerId() { return sellerId; }
    public void setSellerId(long sellerId) { this.sellerId = sellerId; }
    public long getProductId() { return productId; }
    public void setProductId(long productId) { this.productId = productId; }
    public int getQuantity() { return quantity; }
    public void setQuantity(int quantity) { this.quantity = quantity; }
    public BigDecimal getAmount() { return amount; }
    public void setAmount(BigDecimal amount) { this.amount = amount; }
    public BigDecimal getFee() { return fee; }
    public void setFee(BigDecimal fee) { this.fee = fee; }

    private static final com.campus.trade.service.FeeStrategy FEE_STRATEGY =
            new com.campus.trade.service.PercentFeeStrategy();
    /** 平台手续费（由 FeeStrategy 策略计算，不足一分免掉） */
    public static BigDecimal calcFee(BigDecimal amount) {
        return FEE_STRATEGY.feeOf(amount);
    }
    /** 卖家实际收益 = 标价 - 手续费 */
    public BigDecimal sellerIncome() {
        return amount.subtract(fee == null ? BigDecimal.ZERO : fee).setScale(2);
    }
    public OrderStatus getStatus() { return status; }
    public void setStatus(OrderStatus status) { this.status = status; }
    public LocalDateTime getCreateTime() { return createTime; }
    public void setCreateTime(LocalDateTime createTime) { this.createTime = createTime; }
    public LocalDateTime getFinishTime() { return finishTime; }
    public void setFinishTime(LocalDateTime finishTime) { this.finishTime = finishTime; }

    @Override
    public String toString() {
        return "Order{no=" + orderNo + ", buyer=" + buyerId + ", product=" + productId
             + ", qty=" + quantity + ", amount=" + amount + ", status=" + status.getLabel() + "}";
    }
}
