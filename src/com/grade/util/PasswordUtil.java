package com.grade.util;

import java.nio.charset.Charset;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.security.spec.InvalidKeySpecException;
import java.util.Base64;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

/**
 * 密码工具类：使用 JDK 自带 PBKDF2 做加盐哈希，不依赖任何第三方 jar。
 *
 * 存储格式：算法$迭代次数$盐(Base64)$摘要(Base64)
 * 例：PBKDF2WithHmacSHA256$120000$xxxx$yyyy
 *
 * 兼容策略：数据库中若仍是历史明文密码（不含 3 个 $），matches 会按明文比较，
 * 登录成功后由 LoginServlet 自动改写为哈希值，实现平滑升级。
 */
public final class PasswordUtil {

    /** 迭代次数：越大越慢，同时越难被暴力破解 */
    private static final int ITERATIONS = 120000;
    /** 盐长度（字节） */
    private static final int SALT_BYTES = 16;
    /** 摘要长度（位） */
    private static final int KEY_BITS = 256;

    private static final Charset UTF8 = Charset.forName("UTF-8");
    private static final SecureRandom RANDOM = new SecureRandom();
    private static final String ALGORITHM = resolveAlgorithm();

    private PasswordUtil() {
    }

    /** 当前 JDK 实际可用的 PBKDF2 算法名，写进哈希串，保证跨环境可校验 */
    private static String resolveAlgorithm() {
        String[] candidates = {"PBKDF2WithHmacSHA256", "PBKDF2WithHmacSHA1"};
        for (String name : candidates) {
            try {
                SecretKeyFactory.getInstance(name);
                return name;
            } catch (NoSuchAlgorithmException ignored) {
                // 尝试下一个
            }
        }
        throw new IllegalStateException("当前 JDK 不支持 PBKDF2，无法启用密码哈希");
    }

    /** 生成加盐哈希 */
    public static String hash(String raw) {
        if (raw == null) {
            throw new IllegalArgumentException("密码不能为空");
        }
        byte[] salt = new byte[SALT_BYTES];
        RANDOM.nextBytes(salt);
        byte[] digest = pbkdf2(raw, salt, ITERATIONS, ALGORITHM);
        return ALGORITHM + "$" + ITERATIONS + "$"
                + Base64.getEncoder().encodeToString(salt) + "$"
                + Base64.getEncoder().encodeToString(digest);
    }

    /** 校验明文与库中存储值是否匹配 */
    public static boolean matches(String raw, String stored) {
        if (raw == null || stored == null || stored.isEmpty()) {
            return false;
        }
        if (!isHashed(stored)) {
            // 历史明文密码：常量时间比较后交给调用方决定是否升级
            return MessageDigest.isEqual(stored.getBytes(UTF8), raw.getBytes(UTF8));
        }
        String[] parts = stored.split("\\$");
        try {
            int iterations = Integer.parseInt(parts[1]);
            byte[] salt = Base64.getDecoder().decode(parts[2]);
            byte[] expected = Base64.getDecoder().decode(parts[3]);
            byte[] actual = pbkdf2(raw, salt, iterations, parts[0]);
            return MessageDigest.isEqual(expected, actual);
        } catch (RuntimeException e) {
            // 存储值被破坏或格式异常，一律视为校验失败
            return false;
        }
    }

    /** 判断库中存储值是否已经是哈希格式 */
    public static boolean isHashed(String stored) {
        return stored != null && stored.split("\\$").length == 4;
    }

    private static byte[] pbkdf2(String raw, byte[] salt, int iterations, String algorithm) {
        PBEKeySpec spec = new PBEKeySpec(raw.toCharArray(), salt, iterations, KEY_BITS);
        try {
            return SecretKeyFactory.getInstance(algorithm).generateSecret(spec).getEncoded();
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("密码摘要算法不可用：" + algorithm, e);
        } catch (InvalidKeySpecException e) {
            throw new IllegalStateException("密码摘要计算失败", e);
        } finally {
            spec.clearPassword();
        }
    }
}
