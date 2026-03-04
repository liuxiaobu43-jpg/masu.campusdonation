package com.masu.campusdonation.service;

/**
 * 短信发送服务抽象，便于后续切换真实供应商或使用Mock。
 */
public interface SmsService {
    /**
     * 发送短信验证码。
     * @param phone 手机号
     * @param code 验证码内容
     * @return 是否发送成功（Mock 环境恒为 true）
     */
    boolean sendVerificationCode(String phone, String code);
}

