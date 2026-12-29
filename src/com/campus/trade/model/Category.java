package com.campus.trade.model;

/** 商品分类实体 */
public class Category {
    private long categoryId;
    private String name;
    private String description;

    public Category() {}
    public Category(long categoryId, String name, String description) {
        this.categoryId = categoryId;
        this.name = name;
        this.description = description;
    }

    public long getCategoryId() { return categoryId; }
    public void setCategoryId(long categoryId) { this.categoryId = categoryId; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    @Override
    public String toString() {
        return "Category{id=" + categoryId + ", name='" + name + "'}";
    }
}
