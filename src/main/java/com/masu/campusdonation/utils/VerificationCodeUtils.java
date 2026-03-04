package com.masu.campusdonation.utils;

import java.util.Random;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;

public class VerificationCodeUtils {

    // 验证码缓存，key为邮箱，value为验证码和过期时间
    private static final ConcurrentHashMap<String, VerificationCode> CODE_CACHE = new ConcurrentHashMap<>();

    // 验证码有效期（分钟）
    private static final int EXPIRE_MINUTES = 30;

    // 验证码长度
    private static final int CODE_LENGTH = 6;

    /**
     * 生成6位数字验证码
     * @return 验证码
     */
    public static String generateCode() {
        Random random = new Random();
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < CODE_LENGTH; i++) {
            sb.append(random.nextInt(10));
        }
        return sb.toString();
    }

    /**
     * 存储验证码
     * @param email 邮箱
     * @param code 验证码
     */
    public static void storeCode(String email, String code) {
        long expireTime = System.currentTimeMillis() + TimeUnit.MINUTES.toMillis(EXPIRE_MINUTES);

        // 先清除该邮箱的旧验证码（防止覆盖）
        VerificationCode oldCode = CODE_CACHE.get(email);
        if (oldCode != null) {
            System.out.println("清除旧验证码 - 邮箱: " + email + ", 旧验证码: " + oldCode.getCode() + ", 过期时间: " + new java.util.Date(oldCode.getExpireTime()));
        }
        CODE_CACHE.remove(email);
        
        CODE_CACHE.put(email, new VerificationCode(code, expireTime));
        System.out.println("验证码已存储 - 邮箱: " + email + ", 验证码: " + code + ", 过期时间: " + new java.util.Date(expireTime));
        System.out.println("当前缓存中的验证码数量: " + CODE_CACHE.size());
        System.out.println("当前缓存中所有的key: " + CODE_CACHE.keySet());
    }

    /**
     * 验证验证码
     * @param email 邮箱
     * @param code 验证码
     * @return 验证结果
     */
    public static boolean verifyCode(String email, String code) {
        System.out.println("验证码验证 - 邮箱: " + email + ", 输入的验证码: " + code);
        System.out.println("当前缓存中所有的key: " + CODE_CACHE.keySet());

        VerificationCode verificationCode = CODE_CACHE.get(email);
        // 如果是 password_reset_ 前缀的验证请求，但存储时用的是无前缀的key（前端误调注册接口），尝试回退查找
        if (verificationCode == null && email.startsWith("password_reset_")) {
            String plainEmail = email.substring("password_reset_".length());
            verificationCode = CODE_CACHE.get(plainEmail);
            if (verificationCode != null) {
                System.out.println("使用无前缀的验证码进行密码重置验证，邮箱: " + plainEmail);
            }
        }

        if (verificationCode == null) {
            System.out.println("验证码验证失败 - 验证码不存在或已过期");
            System.out.println("缓存中没有找到key: " + email);
            return false;
        }
        
        long currentTime = System.currentTimeMillis();
        long expireTime = verificationCode.getExpireTime();
        System.out.println("验证码验证 - 当前时间: " + new java.util.Date(currentTime) + ", 过期时间: " + new java.util.Date(expireTime));
        
        if (currentTime > expireTime) {
            System.out.println("验证码验证失败 - 验证码已过期");
            CODE_CACHE.remove(email);
            return false;
        }
        
        boolean isValid = verificationCode.getCode().equals(code);
        System.out.println("验证码验证 - 存储的验证码: " + verificationCode.getCode() + ", 验证结果: " + isValid);
        if (isValid) {
            // 成功后清除当前key，同时清除可能的无前缀key，避免重复使用
            CODE_CACHE.remove(email);
            if (email.startsWith("password_reset_")) {
                CODE_CACHE.remove(email.substring("password_reset_".length()));
            }
        }
        return isValid;
    }

    /**
     * 获取验证码剩余有效期（秒）
     * @param email 邮箱
     * @return 剩余秒数，-1表示验证码不存在或已过期
     */
    public static long getRemainingTime(String email) {
        VerificationCode verificationCode = CODE_CACHE.get(email);
        if (verificationCode == null) {
            return -1;
        }
        
        long remainingTime = (verificationCode.getExpireTime() - System.currentTimeMillis()) / 1000;
        if (remainingTime <= 0) {
            CODE_CACHE.remove(email);
            return -1;
        }
        
        return remainingTime;
    }

    /**
     * 获取验证码（仅用于测试）
     * @param email 邮箱
     * @return 验证码，不存在则返回null
     */
    public static String getCode(String email) {
        VerificationCode verificationCode = CODE_CACHE.get(email);
        return verificationCode != null ? verificationCode.getCode() : null;
    }

    /**
     * 清除验证码
     * @param email 邮箱
     */
    public static void clearCode(String email) {
        CODE_CACHE.remove(email);
    }

    /**
     * 验证码内部类
     */
    private static class VerificationCode {
        private String code;
        private long expireTime;

        public VerificationCode(String code, long expireTime) {
            this.code = code;
            this.expireTime = expireTime;
        }

        public String getCode() {
            return code;
        }

        public long getExpireTime() {
            return expireTime;
        }
    }
}
