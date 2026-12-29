package com.campus.trade.service;

import com.campus.trade.dao.JdbcUserDao;
import com.campus.trade.exception.AuthException;
import com.campus.trade.exception.BusinessException;
import com.campus.trade.model.User;
import com.campus.trade.model.UserRole;
import com.campus.trade.util.PasswordUtil;
import java.math.BigDecimal;

/** 用户业务：注册校验、登录、改密、权限 */
public class UserService {
    private final JdbcUserDao dao = new JdbcUserDao();

    public long register(String username, String password) {
        if (username == null || username.length() < 2 || username.length() > 20)
            throw new BusinessException("用户名长度必须 2~20 位");
        if (password == null || password.length() < 6 || password.length() > 20)
            throw new BusinessException("密码长度必须 6~20 位");
        if (dao.findByUsername(username) != null) throw new BusinessException("用户名已存在");
        String[] ph = PasswordUtil.hash(password);
        User u = new User(username, ph[1], ph[0], UserRole.USER, BigDecimal.ZERO);
        return dao.insert(u);
    }

    public User login(String username, String password) {
        User u = dao.findByUsername(username);
        if (u == null) throw new AuthException("用户名或密码错误");
        if (!PasswordUtil.verify(password, u.getSalt(), u.getPasswordHash()))
            throw new AuthException("用户名或密码错误");
        if ("FROZEN".equals(u.getStatus())) throw new AuthException("账号已被冻结");
        return u;
    }

    public boolean changePassword(long userId, String oldPwd, String newPwd) {
        User u = dao.findById(userId);
        if (u == null) throw new BusinessException("用户不存在");
        if (!PasswordUtil.verify(oldPwd, u.getSalt(), u.getPasswordHash()))
            throw new BusinessException("原密码错误");
        if (newPwd == null || newPwd.length() < 6 || newPwd.length() > 20)
            throw new BusinessException("新密码长度必须 6~20 位");
        String[] ph = PasswordUtil.hash(newPwd);   // ph[0]=新盐, ph[1]=新哈希
        return dao.updatePassword(userId, ph[1], ph[0]);
    }

    /** 账户充值：金额校验 + 余额入账 + 流水记录，同一事务 */
    public boolean recharge(long userId, java.math.BigDecimal amount) {
        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0)
            throw new BusinessException("充值金额必须大于 0");
        if (dao.findById(userId) == null) throw new BusinessException("用户不存在，请重新登录");
        try (java.sql.Connection conn = com.campus.trade.util.DBUtil.getConnection()) {
            conn.setAutoCommit(false);
            try {
                dao.updateBalance(conn, userId, amount);
                new com.campus.trade.dao.WalletDao().log(conn, userId, amount, "RECHARGE", "账户充值");
                conn.commit();
                return true;
            } catch (Exception e) {
                conn.rollback();
                throw new BusinessException("充值失败：" + e.getMessage());
            } finally { conn.setAutoCommit(true); }
        } catch (java.sql.SQLException e) { throw new BusinessException("充值失败：" + e.getMessage()); }
    }

    /** 冻结/解冻用户（管理员操作，业务层统一入口） */
    public boolean freeze(long userId, boolean frozen) {
        if (dao.findById(userId) == null) throw new BusinessException("目标用户不存在");
        return dao.updateStatus(userId, frozen ? "FROZEN" : "NORMAL");
    }

    /** 管理员查看全部用户列表（业务层统一入口） */
    public java.util.List<User> listUsers() { return dao.findAll(); }

    /** 查询资金流水明细 */
    public java.util.List<java.util.Map<String, Object>> walletLogs(long userId) {
        return new com.campus.trade.dao.WalletDao().listByUser(userId);
    }

    /** 供测试用：注入 DAO */
    public UserService() {}
}
