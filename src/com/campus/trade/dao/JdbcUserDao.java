package com.campus.trade.dao;

import com.campus.trade.model.User;
import com.campus.trade.model.UserRole;
import com.campus.trade.util.DBUtil;
import java.math.BigDecimal;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

/** 用户 DAO：JDBC 实现 */
public class JdbcUserDao {
    public long insert(User u) {
        String sql = "insert into users(username,password_hash,salt,role,balance,status) values(?,?,?,?,?,'NORMAL')";
        try (Connection conn = DBUtil.getConnection(); PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, u.getUsername()); ps.setString(2, u.getPasswordHash());
            ps.setString(3, u.getSalt()); ps.setString(4, u.getRole().name());
            ps.setBigDecimal(5, u.getBalance());
            ps.executeUpdate();
            ResultSet keys = ps.getGeneratedKeys();
            if (keys.next()) return keys.getLong(1);
        } catch (SQLException e) { throw new RuntimeException("注册失败：" + e.getMessage(), e); }
        return 0;
    }

    public User findByUsername(String username) {
        return query("select * from users where username=?", ps -> ps.setString(1, username));
    }

    public User findById(long id) {
        return query("select * from users where user_id=?", ps -> ps.setLong(1, id));
    }

    public List<User> findAll() {
        List<User> list = new ArrayList<>();
        try (Connection conn = DBUtil.getConnection(); PreparedStatement ps = conn.prepareStatement("select * from users"); ResultSet rs = ps.executeQuery()) {
            while (rs.next()) list.add(map(rs));
        } catch (SQLException e) { throw new RuntimeException("查询用户失败", e); }
        return list;
    }

    public boolean updatePassword(long userId, String hash, String salt) {
        try (Connection conn = DBUtil.getConnection(); PreparedStatement ps = conn.prepareStatement("update users set password_hash=?,salt=? where user_id=?")) {
            ps.setString(1, hash); ps.setString(2, salt); ps.setLong(3, userId); return ps.executeUpdate() == 1;
        } catch (SQLException e) { throw new RuntimeException("修改密码失败", e); }
    }

    public boolean updateBalance(Connection conn, long userId, BigDecimal delta) {
        String sql = delta.signum() >= 0
                ? "update users set balance=balance+? where user_id=?"
                : "update users set balance=balance+? where user_id=? and balance>=-?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setBigDecimal(1, delta); ps.setLong(2, userId);
            if (delta.signum() < 0) ps.setBigDecimal(3, delta);
            return ps.executeUpdate() == 1;
        } catch (SQLException e) { throw new RuntimeException("余额更新失败", e); }
    }

    public boolean updateStatus(long userId, String status) {
        try (Connection conn = DBUtil.getConnection(); PreparedStatement ps = conn.prepareStatement("update users set status=? where user_id=?")) {
            ps.setString(1, status); ps.setLong(2, userId); return ps.executeUpdate() == 1;
        } catch (SQLException e) { throw new RuntimeException("状态更新失败", e); }
    }

    private User query(String sql, StatementSetter setter) {
        try (Connection conn = DBUtil.getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            setter.set(ps);
            try (ResultSet rs = ps.executeQuery()) { if (rs.next()) return map(rs); }
        } catch (SQLException e) { throw new RuntimeException("查询用户失败", e); }
        return null;
    }

    private User map(ResultSet rs) throws SQLException {
        User u = new User();
        u.setUserId(rs.getLong("user_id"));
        u.setUsername(rs.getString("username"));
        u.setPasswordHash(rs.getString("password_hash"));
        u.setSalt(rs.getString("salt"));
        u.setRole(UserRole.valueOf(rs.getString("role")));
        u.setBalance(rs.getBigDecimal("balance"));
        u.setStatus(rs.getString("status"));
        return u;
    }

    @FunctionalInterface
    interface StatementSetter { void set(PreparedStatement ps) throws SQLException; }
}
