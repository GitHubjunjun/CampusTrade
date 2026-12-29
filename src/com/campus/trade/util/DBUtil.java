package com.campus.trade.util;

import java.io.InputStream;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

/** 数据库连接工具：读配置、获取连接、释放资源 */
public final class DBUtil {
    private static String url, user, password;

    static {
        try {
            Properties p = new Properties();
            InputStream in = DBUtil.class.getClassLoader().getResourceAsStream("db.properties");
            if (in == null) throw new RuntimeException("找不到 db.properties");
            p.load(in);
            url = p.getProperty("db.url");
            user = p.getProperty("db.user");
            password = p.getProperty("db.password");
            Class.forName("com.mysql.cj.jdbc.Driver");
        } catch (Exception e) {
            throw new ExceptionInInitializerError(e);
        }
    }

    private DBUtil() {}

    public static Connection getConnection() throws SQLException {
        // 支持测试时通过系统属性覆盖数据库（隔离正式库）
        String target = System.getProperty("db.url", url);
        return DriverManager.getConnection(target, user, password);
    }

    public static void close(AutoCloseable c) {
        if (c != null) { try { c.close(); } catch (Exception ignored) {} }
    }
}
