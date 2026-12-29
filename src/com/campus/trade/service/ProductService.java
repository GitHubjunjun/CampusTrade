package com.campus.trade.service;

import com.campus.trade.dao.ProductDao;
import com.campus.trade.dao.JdbcProductDao;
import com.campus.trade.dao.JdbcUserDao;
import com.campus.trade.exception.BusinessException;
import com.campus.trade.model.Product;
import com.campus.trade.model.ProductStatus;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** 商品业务：参数校验、权限、搜索排序（DAO 可注入，便于测试） */
public class ProductService {
    private final ProductDao dao;

    public ProductService() { this(new JdbcProductDao()); }
    public ProductService(ProductDao dao) { this.dao = dao; }

    public long publish(long sellerId, long categoryId, String title, BigDecimal price,
                        BigDecimal originalPrice, int stock, String description) {
        if (title == null || title.trim().isEmpty()) throw new BusinessException("书名不能为空");
        if (price == null || price.compareTo(BigDecimal.ZERO) <= 0) throw new BusinessException("价格必须大于 0");
        if (stock < 0) throw new BusinessException("库存不能为负");
        Product p = new Product(sellerId, categoryId, title, price, originalPrice, stock, description);
        return dao.insert(p);
    }

    public boolean update(long sellerId, long productId, String title, BigDecimal price, int stock) {
        Product p = requireOwner(sellerId, productId);
        if (p.getStatus() == ProductStatus.SOLD) throw new BusinessException("已售出的商品不能修改");
        if (price == null || price.compareTo(BigDecimal.ZERO) <= 0) throw new BusinessException("价格必须大于 0");
        p.setTitle(title); p.setPrice(price); p.setStock(stock);
        return dao.update(p);
    }

    /** 删除商品：物理删除（与下架区分）；有关联订单的商品不可删除 */
    public boolean delete(long sellerId, long productId) {
        requireOwner(sellerId, productId);
        if (new com.campus.trade.dao.JdbcOrderDao().existsByProduct(productId))
            throw new BusinessException("该商品已有交易记录，不可删除，可选择下架");
        return dao.delete(productId);
    }

    public boolean changeStatus(long sellerId, long productId, ProductStatus status) {
        requireOwner(sellerId, productId);
        return dao.updateStatus(productId, status);
    }

    /** 管理员违规下架 */
    public boolean adminOffShelf(long productId) { return dao.updateStatus(productId, ProductStatus.OFFSHELF); }

    /** 付费置顶：花5元让商品默认排第一并高亮。规则：不可撤销、不可退款；下架/上架/修改详情仍有效 */
    public static final BigDecimal TOP_FEE = new BigDecimal("5.00");
    public boolean buyTop(long sellerId, long productId) {
        Product p = requireOwner(sellerId, productId);
        if (p.isTopped()) throw new BusinessException("该商品已置顶，无需重复购买");
        if (p.getStatus() != ProductStatus.ONSALE) throw new BusinessException("只有在售商品可以置顶");
        JdbcUserDao userDao = new JdbcUserDao();
        try (java.sql.Connection conn = com.campus.trade.util.DBUtil.getConnection()) {
            conn.setAutoCommit(false);
            try {
                if (!userDao.updateBalance(conn, sellerId, TOP_FEE.negate()))
                    throw new BusinessException("余额不足，置顶需要5元");
                userDao.updateBalance(conn, 1L, TOP_FEE);   // 置顶费进管理员账户
                dao.setTopped(productId, true);
                new com.campus.trade.dao.WalletDao().log(conn, sellerId, TOP_FEE.negate(), "TOP", "商品置顶费：" + p.getTitle());
                conn.commit();
            } catch (Exception e) {
                conn.rollback();
                if (e instanceof BusinessException) throw (BusinessException) e;
                throw new BusinessException("置顶失败：" + e.getMessage());
            } finally { conn.setAutoCommit(true); }
        } catch (java.sql.SQLException e) { throw new BusinessException("获取连接失败", e); }
        return true;
    }

    /** 置顶规则说明（前端感叹号提示用） */
    public static String topRule() {
        return "置顶规则：支付5元后，商品在默认排序中置顶并高亮显示。"
             + "置顶费用不可退、不可撤销；商品仍可正常下架、上架和修改详情。"
             + "下架期间置顶保留，重新上架后依然置顶。";
    }

    public List<Product> search(String keyword, Long categoryId, BigDecimal min, BigDecimal max) {
        return dao.search(keyword, categoryId, min, max);
    }

    /** Comparator 价格排序（符合方案要求：不用 Stream） */
    public List<Product> sortByPrice(List<Product> src, boolean asc) {
        List<Product> list = new ArrayList<>(src);
        Comparator<Product> cmp = Comparator.comparing(Product::getPrice);
        list.sort(asc ? cmp : cmp.reversed());
        return list;
    }

    public Product findById(long id) { return dao.findById(id); }
    public List<Product> findAll() { return dao.findAll(); }
    /** 按创建时间排序 */
    public List<Product> sortByTime(boolean asc) { return dao.findAllByTime(asc); }
    public List<Product> findBySeller(long sellerId) {
        List<Product> list = new ArrayList<>();
        for (Product p : dao.findAll()) if (p.getSellerId() == sellerId) list.add(p);
        return list;
    }

    private Product requireOwner(long sellerId, long productId) {
        Product p = dao.findById(productId);
        if (p == null) throw new BusinessException("商品不存在");
        if (p.getSellerId() != sellerId) throw new BusinessException("只能操作自己发布的商品");
        return p;
    }
}
