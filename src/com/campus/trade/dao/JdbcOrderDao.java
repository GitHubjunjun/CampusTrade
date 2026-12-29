package com.campus.trade.dao;

import com.campus.trade.model.Order;
import com.campus.trade.model.OrderStatus;
import com.campus.trade.util.DBUtil;
import java.math.BigDecimal;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

/** 订单 DAO：JDBC 实现，支持外部 Connection 参与事务 */
public class JdbcOrderDao {
    public long insert(Connection conn, Order o) throws SQLException {
        String sql = "insert into orders(order_no,buyer_id,seller_id,product_id,quantity,amount,fee,status) values(?,?,?,?,?,?,?,'PENDING')";
        try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, o.getOrderNo()); ps.setLong(2, o.getBuyerId());
            ps.setLong(3, o.getSellerId()); ps.setLong(4, o.getProductId());
            ps.setInt(5, o.getQuantity()); ps.setBigDecimal(6, o.getAmount());
            ps.setBigDecimal(7, o.getFee());
            ps.executeUpdate();
            ResultSet keys = ps.getGeneratedKeys();
            if (keys.next()) return keys.getLong(1);
        }
        return 0;
    }

    public Order findByOrderNo(String no) {
        return queryOne("select * from orders where order_no=?", ps -> ps.setString(1, no));
    }

    /** 商品是否有关联订单（有关联则不可物理删除） */
    public boolean existsByProduct(long productId) {
        String sql = "select count(*) from orders where product_id=?";
        try (Connection conn = DBUtil.getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, productId);
            try (ResultSet rs = ps.executeQuery()) { return rs.next() && rs.getInt(1) > 0; }
        } catch (SQLException e) { throw new RuntimeException("查询订单失败", e); }
    }

    public boolean existsPurchased(long buyerId, long productId) {
        String sql = "select count(*) from orders where buyer_id=? and product_id=? and status in ('PENDING','DONE')";
        try (Connection conn = DBUtil.getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, buyerId); ps.setLong(2, productId);
            try (ResultSet rs = ps.executeQuery()) { return rs.next() && rs.getInt(1) > 0; }
        } catch (SQLException e) { throw new RuntimeException("查询订单失败", e); }
    }

    public boolean updateStatus(Connection conn, long orderId, OrderStatus status) throws SQLException {
        String sql = "update orders set status=?,finish_time=case when ?='DONE' then now() else finish_time end where order_id=?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, status.name()); ps.setString(2, status.name()); ps.setLong(3, orderId);
            return ps.executeUpdate() == 1;
        }
    }

    public List<Order> findByBuyer(long buyerId) { return list("select * from orders where buyer_id=?", ps -> ps.setLong(1, buyerId)); }
    public List<Order> findBySeller(long sellerId) { return list("select * from orders where seller_id=?", ps -> ps.setLong(1, sellerId)); }

    public BigDecimal totalSales() {
        String sql = "select coalesce(sum(amount),0) from orders where status='DONE'";
        try (Connection conn = DBUtil.getConnection(); PreparedStatement ps = conn.prepareStatement(sql); ResultSet rs = ps.executeQuery()) {
            return rs.next() ? rs.getBigDecimal(1) : BigDecimal.ZERO;
        } catch (SQLException e) { throw new RuntimeException("统计失败", e); }
    }

    public List<String> categoryReport() {
        String sql = "select c.name,count(o.order_id),coalesce(sum(o.amount),0) from categories c left join products p on c.category_id=p.category_id left join orders o on p.product_id=o.product_id and o.status='DONE' group by c.category_id,c.name";
        List<String> list = new ArrayList<>();
        try (Connection conn = DBUtil.getConnection(); PreparedStatement ps = conn.prepareStatement(sql); ResultSet rs = ps.executeQuery()) {
            while (rs.next()) list.add(rs.getString(1) + " | " + rs.getInt(2) + "笔 | ¥" + rs.getBigDecimal(3));
        } catch (SQLException e) { throw new RuntimeException("分类统计失败", e); }
        return list;
    }

    private Order queryOne(String sql, StatementSetter setter) {
        try (Connection conn = DBUtil.getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            setter.set(ps);
            try (ResultSet rs = ps.executeQuery()) { if (rs.next()) return map(rs); }
        } catch (SQLException e) { throw new RuntimeException("查询订单失败", e); }
        return null;
    }

    private List<Order> list(String sql, StatementSetter setter) {
        List<Order> list = new ArrayList<>();
        try (Connection conn = DBUtil.getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            setter.set(ps);
            try (ResultSet rs = ps.executeQuery()) { while (rs.next()) list.add(map(rs)); }
        } catch (SQLException e) { throw new RuntimeException("查询订单失败", e); }
        return list;
    }

    private Order map(ResultSet rs) throws SQLException {
        Order o = new Order();
        o.setOrderId(rs.getLong("order_id")); o.setOrderNo(rs.getString("order_no"));
        o.setBuyerId(rs.getLong("buyer_id")); o.setSellerId(rs.getLong("seller_id"));
        o.setProductId(rs.getLong("product_id")); o.setQuantity(rs.getInt("quantity"));
        o.setAmount(rs.getBigDecimal("amount"));
        o.setFee(rs.getBigDecimal("fee"));
        o.setStatus(OrderStatus.valueOf(rs.getString("status")));
        return o;
    }

    @FunctionalInterface
    interface StatementSetter { void set(PreparedStatement ps) throws SQLException; }
}
