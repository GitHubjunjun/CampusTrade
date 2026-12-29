package com.campus.trade.util;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import java.security.SecureRandom;
import java.util.Base64;

/**
 * 密码工具：PBKDF2WithHmacSHA256 + 随机盐 + 10 万次迭代（JDK 原生，零第三方依赖）
 * 不存明文。返回 {salt, hash}，hash 为 Base64 编码。
 */
public final class PasswordUtil {
    private static final String ALGO = "PBKDF2WithHmacSHA256";
    private static final int ITERATIONS = 100_000;
    private static final int KEY_LEN = 256;
    private static final int SALT_LEN = 16;
    private static final SecureRandom RND = new SecureRandom();

    private PasswordUtil() {}

    /** 生成新盐和哈希，返回 {salt(Base64), hash(Base64)} */
    public static String[] hash(String plain) {
        byte[] salt = new byte[SALT_LEN];
        RND.nextBytes(salt);
        return new String[]{Base64.getEncoder().encodeToString(salt), pbkdf2(plain, salt)};
    }

    /** 用指定盐（Base64）计算哈希——用于初始化固定账号 */
    public static String hashWithSalt(String plain, String saltBase64) {
        return pbkdf2(plain, Base64.getDecoder().decode(saltBase64));
    }

    public static boolean verify(String plain, String salt, String hash) {
        return constantTimeEquals(hashWithSalt(plain, salt), hash);
    }

    private static String pbkdf2(String plain, byte[] salt) {
        try {
            PBEKeySpec spec = new PBEKeySpec(plain.toCharArray(), salt, ITERATIONS, KEY_LEN);
            byte[] out = SecretKeyFactory.getInstance(ALGO).generateSecret(spec).getEncoded();
            spec.clearPassword();
            return Base64.getEncoder().encodeToString(out);
        } catch (Exception e) { throw new RuntimeException("密码哈希失败", e); }
    }

    /** 定长比较，避免时序侧信道 */
    private static boolean constantTimeEquals(String a, String b) {
        if (a == null || b == null) return false;
        byte[] x = a.getBytes(), y = b.getBytes();
        if (x.length != y.length) return false;
        int diff = 0;
        for (int i = 0; i < x.length; i++) diff |= x[i] ^ y[i];
        return diff == 0;
    }
}
