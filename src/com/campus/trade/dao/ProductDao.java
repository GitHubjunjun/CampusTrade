package com.campus.trade.dao;

import com.campus.trade.model.Product;
import com.campus.trade.model.ProductStatus;
import java.math.BigDecimal;
import java.util.List;

/** 商品 DAO 接口：内存实现与 JDBC 实现共同遵守 */
public interface ProductDao {
    long insert(Product p);
    Product findById(long productId);
    List<Product> findAll();
    /** 按创建时间排序：asc 升序 / 降序 */
    List<Product> findAllByTime(boolean asc);
    List<Product> search(String keyword, Long categoryId, BigDecimal min, BigDecimal max);
    boolean update(Product p);
    boolean delete(long productId);
    boolean updateStatus(long productId, ProductStatus status);
    boolean setTopped(long productId, boolean topped);
    boolean reserve(long productId, int qty);
    /** 在指定事务连接内预订库存（保证失败可回滚） */
    boolean reserve(java.sql.Connection conn, long productId, int qty);
    boolean release(long productId, int qty);
    /** 事务内回补库存 */
    boolean release(java.sql.Connection conn, long productId, int qty);
    /** 事务内改商品状态 */
    boolean updateStatus(java.sql.Connection conn, long productId, ProductStatus status);
}
