package com.campus.trade.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** 用户实体：封装属性，提供构造与访问方法 */
public class User {
    private long userId;
    private String username;
    private String passwordHash;
    private String salt;
    private UserRole role;
    private BigDecimal balance;
    private String status;
    private LocalDateTime createTime;

    public User() { this.balance = BigDecimal.ZERO; }

    public User(String username, String passwordHash, String salt, UserRole role, BigDecimal balance) {
        this.username = username;
        this.passwordHash = passwordHash;
        this.salt = salt;
        this.role = role;
        this.balance = balance;
        this.status = "NORMAL";
    }

    public long getUserId() { return userId; }
    public void setUserId(long userId) { this.userId = userId; }
    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }
    public String getPasswordHash() { return passwordHash; }
    public void setPasswordHash(String passwordHash) { this.passwordHash = passwordHash; }
    public String getSalt() { return salt; }
    public void setSalt(String salt) { this.salt = salt; }
    public UserRole getRole() { return role; }
    public void setRole(UserRole role) { this.role = role; }
    public BigDecimal getBalance() { return balance; }
    public void setBalance(BigDecimal balance) { this.balance = balance; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public LocalDateTime getCreateTime() { return createTime; }
    public void setCreateTime(LocalDateTime createTime) { this.createTime = createTime; }

    @Override
    public String toString() {
        return "User{id=" + userId + ", username='" + username + "', role=" + role
             + ", balance=" + balance + ", status=" + status + "}";
    }
}
