package com.campus.trade.model;

/** 商品状态：在售、已预订、已售出、已下架 */
public enum ProductStatus {
    ONSALE("在售"), RESERVED("已预订"), SOLD("已售出"), OFFSHELF("已下架");

    private final String label;
    ProductStatus(String label) { this.label = label; }
    public String getLabel() { return label; }
}
