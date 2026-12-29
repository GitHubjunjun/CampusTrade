package com.campus.trade.dao;

import com.campus.trade.util.DBUtil;
import java.math.BigDecimal;
import java.sql.*;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** 资金流水 DAO：记录每笔余额变动，供余额明细查看 */
public class WalletDao {
    /** 在事务连接内记流水 */
    public void log(Connection conn, long userId, BigDecimal amount, String type, String remark) {
        String sql = "insert into wallet_log(user_id,amount,type,remark) values(?,?,?,?)";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, userId); ps.setBigDecimal(2, amount);
            ps.setString(3, type); ps.setString(4, remark);
            ps.executeUpdate();
        } catch (SQLException e) { throw new RuntimeException("记录流水失败", e); }
    }

    /** 独立连接记流水（充值等） */
    public void log(long userId, BigDecimal amount, String type, String remark) {
        try (Connection conn = DBUtil.getConnection()) { log(conn, userId, amount, type, remark); }
        catch (SQLException e) { throw new RuntimeException("获取连接失败", e); }
    }

    public List<Map<String, Object>> listByUser(long userId) {
        List<Map<String, Object>> list = new ArrayList<>();
        String sql = "select amount,type,remark,create_time from wallet_log where user_id=? order by log_id desc";
        try (Connection conn = DBUtil.getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Map<String, Object> m = new LinkedHashMap<>();
                    m.put("amount", rs.getBigDecimal("amount").toPlainString());
                    m.put("type", rs.getString("type"));
                    m.put("remark", rs.getString("remark"));
                    m.put("time", rs.getTimestamp("create_time").toString());
                    list.add(m);
                }
            }
        } catch (SQLException e) { throw new RuntimeException("查询流水失败", e); }
        return list;
    }
}
