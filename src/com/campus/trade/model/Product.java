package com.campus.trade.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** 商品实体：private 属性 + 构造 + Getter/Setter + toString */
public class Product {
    private long productId;
    private long sellerId;
    private long categoryId;
    private String title;
    private BigDecimal originalPrice; // 原始价格（全新价，选填）
    private BigDecimal price;          // 二手成交价
    private int stock;
    private ProductStatus status;
    private boolean topped = false; // 付费5元置顶（不可退）
    private String description;
    private LocalDateTime createTime;

    public Product() { this.price = BigDecimal.ZERO; this.status = ProductStatus.ONSALE; }

    public Product(long sellerId, long categoryId, String title, BigDecimal price,
                   BigDecimal originalPrice, int stock, String description) {
        this.sellerId = sellerId;
        this.categoryId = categoryId;
        this.title = title;
        this.originalPrice = originalPrice;
        this.price = price;
        this.stock = stock;
        this.description = description;
        this.status = ProductStatus.ONSALE;
    }

    public long getProductId() { return productId; }
    public void setProductId(long productId) { this.productId = productId; }
    public long getSellerId() { return sellerId; }
    public void setSellerId(long sellerId) { this.sellerId = sellerId; }
    public long getCategoryId() { return categoryId; }
    public void setCategoryId(long categoryId) { this.categoryId = categoryId; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public BigDecimal getOriginalPrice() { return originalPrice; }
    public void setOriginalPrice(BigDecimal originalPrice) { this.originalPrice = originalPrice; }
    public BigDecimal getPrice() { return price; }
    public void setPrice(BigDecimal price) { this.price = price; }
    public int getStock() { return stock; }
    public void setStock(int stock) { this.stock = stock; }
    public ProductStatus getStatus() { return status; }
    public void setStatus(ProductStatus status) { this.status = status; }
    public boolean isTopped() { return topped; }
    public void setTopped(boolean topped) { this.topped = topped; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public LocalDateTime getCreateTime() { return createTime; }
    public void setCreateTime(LocalDateTime createTime) { this.createTime = createTime; }

    @Override
    public String toString() {
        String orig = originalPrice == null ? "" : " [原价¥" + originalPrice + "]";
        return "Product{id=" + productId + ", " + title + ", 二手价¥" + price + orig
             + ", stock=" + stock + ", " + status.getLabel() + "}";
    }
}
