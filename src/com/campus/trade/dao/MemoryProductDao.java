package com.campus.trade.dao;

import com.campus.trade.model.Product;
import com.campus.trade.model.ProductStatus;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** 内存商品 DAO：ArrayList + 泛型，用于单元测试和固定数据演示 */
public class MemoryProductDao implements ProductDao {
    private final List<Product> items = new ArrayList<>();
    private long nextId = 1;

    public long insert(Product p) {
        p.setProductId(nextId++);
        items.add(p);
        return p.getProductId();
    }

    public Product findById(long productId) {
        for (Product p : items) if (p.getProductId() == productId) return p;
        return null;
    }

    public List<Product> findAll() { return new ArrayList<>(items); }

    public List<Product> findAllByTime(boolean asc) {
        List<Product> list = new ArrayList<>(items);
        // 内存 DAO 用 id 近似创建时间（后发布的 id 更大）
        list.sort((a, b) -> asc ? Long.compare(a.getProductId(), b.getProductId())
                                : Long.compare(b.getProductId(), a.getProductId()));
        return list;
    }

    public List<Product> search(String keyword, Long categoryId, BigDecimal min, BigDecimal max) {
        List<Product> result = new ArrayList<>();
        for (Product p : items) {
            if (p.getStatus() != ProductStatus.ONSALE || p.getStock() <= 0) continue;
            if (keyword != null && !keyword.isEmpty() && !p.getTitle().contains(keyword)
                    && (p.getDescription() == null || !p.getDescription().contains(keyword))) continue;
            if (categoryId != null && p.getCategoryId() != categoryId) continue;
            if (min != null && p.getPrice().compareTo(min) < 0) continue;
            if (max != null && p.getPrice().compareTo(max) > 0) continue;
            result.add(p);
        }
        // 置顶商品优先（默认排序）
        result.sort((a, b) -> Boolean.compare(b.isTopped(), a.isTopped()));
        return result;
    }

    public boolean setTopped(long productId, boolean topped) {
        Product p = findById(productId);
        if (p == null) return false;
        p.setTopped(topped);
        return true;
    }

    public boolean update(Product p) {
        Product old = findById(p.getProductId());
        if (old == null) return false;
        old.setTitle(p.getTitle());
        old.setOriginalPrice(p.getOriginalPrice());
        old.setPrice(p.getPrice());
        old.setStock(p.getStock());
        old.setCategoryId(p.getCategoryId());
        return true;
    }

    public boolean delete(long productId) { return items.removeIf(p -> p.getProductId() == productId); }

    public boolean updateStatus(long productId, ProductStatus status) {
        Product p = findById(productId);
        if (p == null) return false;
        p.setStatus(status);
        return true;
    }

    public boolean reserve(java.sql.Connection conn, long productId, int qty) { return reserve(productId, qty); }

    public boolean reserve(long productId, int qty) {
        Product p = findById(productId);
        if (p == null || p.getStatus() != ProductStatus.ONSALE || p.getStock() < qty) return false;
        p.setStock(p.getStock() - qty);
        if (p.getStock() == 0) p.setStatus(ProductStatus.RESERVED);
        return true;
    }

    public boolean release(java.sql.Connection conn, long productId, int qty) { return release(productId, qty); }
    public boolean updateStatus(java.sql.Connection conn, long productId, ProductStatus status) { return updateStatus(productId, status); }

    public boolean release(long productId, int qty) {
        Product p = findById(productId);
        if (p == null) return false;
        p.setStock(p.getStock() + qty);
        if (p.getStatus() == ProductStatus.RESERVED) p.setStatus(ProductStatus.ONSALE);
        return true;
    }
}
