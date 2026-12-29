package com.campus.trade.dao;

import com.campus.trade.model.Product;
import com.campus.trade.model.ProductStatus;
import com.campus.trade.util.DBUtil;
import java.math.BigDecimal;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

/** JDBC 商品 DAO：PreparedStatement + ResultSet + try-with-resources */
public class JdbcProductDao implements ProductDao {

    public long insert(Product p) {
        String sql = "insert into products(seller_id,category_id,title,price,original_price,stock,status,description) values(?,?,?,?,?,?,?,?)";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setLong(1, p.getSellerId()); ps.setLong(2, p.getCategoryId());
            ps.setString(3, p.getTitle()); ps.setBigDecimal(4, p.getPrice());
            ps.setBigDecimal(5, p.getOriginalPrice()); ps.setInt(6, p.getStock());
            ps.setString(7, p.getStatus().name()); ps.setString(8, p.getDescription());
            ps.executeUpdate();
            ResultSet keys = ps.getGeneratedKeys();
            if (keys.next()) return keys.getLong(1);
        } catch (SQLException e) { throw new RuntimeException("发布商品失败：" + e.getMessage(), e); }
        return 0;
    }

    public Product findById(long productId) {
        return queryOne("select * from products where product_id=?", ps -> ps.setLong(1, productId));
    }

    public List<Product> findAll() {
        List<Product> list = new ArrayList<>();
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement("select * from products order by product_id");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) list.add(map(rs));
        } catch (SQLException e) { throw new RuntimeException("查询商品失败", e); }
        return list;
    }

    public List<Product> findAllByTime(boolean asc) {
        List<Product> list = new ArrayList<>();
        String sql = "select * from products order by create_time " + (asc ? "asc" : "desc");
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) list.add(map(rs));
        } catch (SQLException e) { throw new RuntimeException("时间排序查询失败", e); }
        return list;
    }

    public List<Product> search(String keyword, Long categoryId, BigDecimal min, BigDecimal max) {
        StringBuilder sql = new StringBuilder("select * from products where status='ONSALE' and stock>0");
        List<Object> args = new ArrayList<>();
        if (keyword != null && !keyword.isEmpty()) { sql.append(" and (title like ? or description like ?)"); args.add("%"+keyword+"%"); args.add("%"+keyword+"%"); }
        if (categoryId != null) { sql.append(" and category_id=?"); args.add(categoryId); }
        if (min != null) { sql.append(" and price>=?"); args.add(min); }
        if (max != null) { sql.append(" and price<=?"); args.add(max); }
        sql.append(" order by topped desc, product_id");  // 置顶商品优先
        List<Product> list = new ArrayList<>();
        try (Connection conn = DBUtil.getConnection(); PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            for (int i = 0; i < args.size(); i++) ps.setObject(i + 1, args.get(i));
            try (ResultSet rs = ps.executeQuery()) { while (rs.next()) list.add(map(rs)); }
        } catch (SQLException e) { throw new RuntimeException("搜索商品失败", e); }
        return list;
    }

    public boolean update(Product p) {
        String sql = "update products set title=?,price=?,original_price=?,stock=?,category_id=? where product_id=?";
        try (Connection conn = DBUtil.getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, p.getTitle()); ps.setBigDecimal(2, p.getPrice());
            ps.setBigDecimal(3, p.getOriginalPrice()); ps.setInt(4, p.getStock());
            ps.setLong(5, p.getCategoryId()); ps.setLong(6, p.getProductId());
            return ps.executeUpdate() == 1;
        } catch (SQLException e) { throw new RuntimeException("修改商品失败", e); }
    }

    public boolean delete(long productId) {
        try (Connection conn = DBUtil.getConnection(); PreparedStatement ps = conn.prepareStatement("delete from products where product_id=?")) {
            ps.setLong(1, productId); return ps.executeUpdate() == 1;
        } catch (SQLException e) { throw new RuntimeException("删除商品失败", e); }
    }

    /** 悲观行锁：在事务内锁定商品行（SELECT ... FOR UPDATE），与条件更新配合防超卖 */
    public Product lockById(Connection conn, long productId) {
        String sql = "select * from products where product_id=? for update";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, productId);
            try (ResultSet rs = ps.executeQuery()) { return rs.next() ? map(rs) : null; }
        } catch (SQLException e) { throw new RuntimeException("锁定商品失败", e); }
    }

    public boolean setTopped(long productId, boolean topped) {
        try (Connection conn = DBUtil.getConnection(); PreparedStatement ps = conn.prepareStatement("update products set topped=? where product_id=?")) {
            ps.setInt(1, topped ? 1 : 0); ps.setLong(2, productId); return ps.executeUpdate() == 1;
        } catch (SQLException e) { throw new RuntimeException("设置置顶失败", e); }
    }

    public boolean updateStatus(long productId, ProductStatus status) {
        try (Connection conn = DBUtil.getConnection(); PreparedStatement ps = conn.prepareStatement("update products set status=? where product_id=?")) {
            ps.setString(1, status.name()); ps.setLong(2, productId); return ps.executeUpdate() == 1;
        } catch (SQLException e) { throw new RuntimeException("状态更新失败", e); }
    }

    /** 事务内预订：用传入的 conn，失败时随事务一起回滚 */
    public boolean reserve(Connection conn, long productId, int qty) {
        // 注意：MySQL SET 从左到右求值，状态判断必须先于 stock 更新，用旧库存==qty 判断是否扣完
        String sql = "update products set status=case when stock=? then 'RESERVED' else status end,stock=stock-? where product_id=? and status='ONSALE' and stock>=?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, qty); ps.setInt(2, qty); ps.setLong(3, productId); ps.setInt(4, qty);
            return ps.executeUpdate() == 1;
        } catch (SQLException e) { throw new RuntimeException("预订商品失败", e); }
    }

    public boolean reserve(long productId, int qty) {
        try (Connection conn = DBUtil.getConnection()) { return reserve(conn, productId, qty); }
        catch (SQLException e) { throw new RuntimeException("获取连接失败", e); }
    }

    public boolean release(Connection conn, long productId, int qty) {
        String sql = "update products set stock=stock+?,status=case when status='RESERVED' then 'ONSALE' else status end where product_id=?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, qty); ps.setLong(2, productId); return ps.executeUpdate() == 1;
        } catch (SQLException e) { throw new RuntimeException("释放库存失败", e); }
    }

    public boolean release(long productId, int qty) {
        try (Connection conn = DBUtil.getConnection()) { return release(conn, productId, qty); }
        catch (SQLException e) { throw new RuntimeException("获取连接失败", e); }
    }

    public boolean updateStatus(Connection conn, long productId, ProductStatus status) {
        try (PreparedStatement ps = conn.prepareStatement("update products set status=? where product_id=?")) {
            ps.setString(1, status.name()); ps.setLong(2, productId); return ps.executeUpdate() == 1;
        } catch (SQLException e) { throw new RuntimeException("状态更新失败", e); }
    }

    private Product queryOne(String sql, StatementSetter setter) {
        try (Connection conn = DBUtil.getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            setter.set(ps);
            try (ResultSet rs = ps.executeQuery()) { if (rs.next()) return map(rs); }
        } catch (SQLException e) { throw new RuntimeException("查询失败", e); }
        return null;
    }

    private Product map(ResultSet rs) throws SQLException {
        Product p = new Product();
        p.setProductId(rs.getLong("product_id"));
        p.setSellerId(rs.getLong("seller_id"));
        p.setCategoryId(rs.getLong("category_id"));
        p.setTitle(rs.getString("title"));
        BigDecimal orig = rs.getBigDecimal("original_price");
        p.setOriginalPrice(orig);
        p.setPrice(rs.getBigDecimal("price"));
        p.setStock(rs.getInt("stock"));
        p.setStatus(ProductStatus.valueOf(rs.getString("status")));
        p.setTopped(rs.getInt("topped") == 1);
        p.setDescription(rs.getString("description"));
        return p;
    }

    @FunctionalInterface
    interface StatementSetter { void set(PreparedStatement ps) throws SQLException; }
}
