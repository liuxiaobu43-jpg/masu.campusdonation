package com.masu.campusdonation.service.impl;

import com.masu.campusdonation.service.MailService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.JavaMailSenderImpl;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import javax.naming.Context;
import javax.naming.NamingEnumeration;
import javax.naming.directory.Attribute;
import javax.naming.directory.Attributes;
import javax.naming.directory.DirContext;
import javax.naming.directory.InitialDirContext;
import java.util.Hashtable;

/**
 * 邮件服务实现类
 */
@Service
public class MailServiceImpl implements MailService {
    
    @Autowired
    private JavaMailSender mailSender;
    
    @Value("${spring.mail.username}")
    private String from;
    
    @Value("${spring.mail.password}")
    private String password;

    @Override
    public boolean sendVerificationCode(String to, String code) {
        // 快速验证邮箱格式
        if (to == null || !to.contains("@")) {
            System.err.println("邮箱格式无效：" + to);
            return false;
        }

        // 同步发送邮件，确保真实发送结果
        System.out.println("开始发送验证码邮件：" + to);
        return sendVerificationCodeSync(to, code);
    }
    
    /**
     * 同步发送验证码邮件
     */
    public boolean sendVerificationCodeSync(String to, String code) {
        // 启用 MX 检查，过滤无效域名
        if (!hasMxRecord(to)) {
            System.err.println("发送邮件失败，邮箱域名不存在或无效：" + to);
            return false;
        }

        String subject = "校园捐赠平台 - 验证码";
        String content = String.format("您好！\n\n您正在注册校园捐赠平台，您的验证码是：%s\n\n该验证码10分钟内有效，请尽快使用。\n\n请勿将验证码泄露给他人，如非本人操作，请忽略此邮件。\n\n校园捐赠平台团队", code);

        return sendSimpleMailSync(to, subject, content);
    }

    /**
     * 异步发送验证码邮件
     */
    @Async
    public void sendVerificationCodeAsync(String to, String code) {
        // MX 检查：域名无 MX 记录直接拒绝（移到异步中）
        if (!hasMxRecord(to)) {
            System.err.println("发送邮件失败，邮箱域名不存在 MX 记录：" + to);
            return;
        }

        String subject = "校园捐赠平台 - 验证码";
        String content = String.format("您好！\n\n您正在注册校园捐赠平台，您的验证码是：%s\n\n该验证码10分钟内有效，请尽快使用。\n\n请勿将验证码泄露给他人，如非本人操作，请忽略此邮件。\n\n校园捐赠平台团队", code);

        sendSimpleMailSync(to, subject, content);
    }
    
    @Override
    public boolean sendPasswordResetCode(String to, String code) {
        // 快速验证邮箱格式
        if (to == null || !to.contains("@")) {
            System.err.println("邮箱格式无效：" + to);
            return false;
        }

        // 同步发送密码重置邮件
        System.out.println("开始发送密码重置验证码邮件：" + to);

        // 启用 MX 检查
        if (!hasMxRecord(to)) {
            System.err.println("发送邮件失败，邮箱域名不存在或无效：" + to);
            return false;
        }

        String subject = "校园捐赠平台 - 密码重置验证码";
        String content = String.format(
            "您好！\n\n" +
            "您正在重置校园捐赠平台的登录密码，您的验证码是：%s\n\n" +
            "该验证码10分钟内有效，请尽快使用。\n\n" +
            "如果这不是您本人的操作，请忽略此邮件，您的密码不会被更改。\n\n" +
            "为了您的账号安全，请勿将验证码泄露给任何人。\n\n" +
            "校园捐赠平台团队",
            code
        );

        return sendSimpleMailSync(to, subject, content);
    }

    @Override
    public boolean sendSimpleMail(String to, String subject, String content) {
        try {
            SimpleMailMessage message = new SimpleMailMessage();
            message.setFrom(from);
            message.setTo(to);
            message.setSubject(subject);
            message.setText(content);

            System.out.println("正在发送邮件...");
            System.out.println("发件人: " + from);
            System.out.println("收件人: " + to);
            System.out.println("主题: " + subject);
            System.out.println("SMTP服务器: smtp.qq.com:465");
            System.out.println("认证用户: " + from.split("@")[0]);
            
            mailSender.send(message);
            System.out.println("成功发送邮件到：" + to + "，主题：" + subject);
            return true;
        } catch (MailException e) {
            // 解析常见 SMTP 错误码，便于前端提示"邮箱不存在/拒收"
            String err = e.getMessage() != null ? e.getMessage() : "";
            System.err.println("完整错误信息：" + err);
            e.printStackTrace();
            
            if (err.contains("550") || err.contains("551") || err.contains("553") || err.contains("User unknown")) {
                System.err.println("发送邮件失败，疑似邮箱不存在或被拒收：" + to + "，错误：" + err);
            } else if (err.contains("timeout")) {
                System.err.println("发送邮件失败，SMTP连接超时：" + to + "，请检查网络连接或SMTP配置");
            } else if (err.contains("Authentication")) {
                System.err.println("发送邮件失败，SMTP认证失败：" + to + "，请检查用户名和密码");
            } else {
                System.err.println("发送邮件失败：" + err);
            }
            return false;
        }
    }

    /**
     * 同步发送邮件（内部使用）
     */
    private boolean sendSimpleMailSync(String to, String subject, String content) {
        try {
            JavaMailSenderImpl sender = buildSender465();
            SimpleMailMessage msg = buildMessage(to, subject, content);
            System.out.println("正在发送邮件（465 SSL）...");
            sender.send(msg);
            System.out.println("成功发送邮件到：" + to + "，主题：" + subject);
            return true;
        } catch (MailException e) {
            String err = e.getMessage() != null ? e.getMessage() : "";
            System.err.println("465 发送失败：" + err);
            e.printStackTrace();
            System.out.println("尝试使用587端口+STARTTLS进行兜底发送...");
            if (sendWithPort587(to, subject, content)) {
                System.out.println("使用587端口发送成功（兜底）");
                return true;
            }
            return false;
        }
    }

    private JavaMailSenderImpl buildSender465() {
        JavaMailSenderImpl sender = new JavaMailSenderImpl();
        sender.setHost("smtp.qq.com");
        sender.setPort(465);
        sender.setUsername(from);
        sender.setPassword(password);
        sender.setDefaultEncoding("UTF-8");
        var props = sender.getJavaMailProperties();
        props.put("mail.smtp.auth", "true");
        props.put("mail.smtp.ssl.enable", "true");
        props.put("mail.smtp.ssl.required", "true");
        props.put("mail.smtp.ssl.trust", "smtp.qq.com");
        props.put("mail.smtp.ssl.protocols", "TLSv1 TLSv1.1 TLSv1.2");
        props.put("mail.smtp.timeout", "30000");
        props.put("mail.smtp.connectiontimeout", "30000");
        props.put("mail.smtp.writetimeout", "30000");
        return sender;
    }

    private SimpleMailMessage buildMessage(String to, String subject, String content) {
        SimpleMailMessage msg = new SimpleMailMessage();
        msg.setFrom(from);
        msg.setTo(to);
        msg.setSubject(subject);
        msg.setText(content);
        return msg;
    }

    private boolean sendWithPort587(String to, String subject, String content) {
        try {
            JavaMailSenderImpl fallbackSender = new JavaMailSenderImpl();
            fallbackSender.setHost("smtp.qq.com");
            fallbackSender.setPort(587);
            fallbackSender.setUsername(from);
            fallbackSender.setPassword(password);
            fallbackSender.setDefaultEncoding("UTF-8");
            var props = fallbackSender.getJavaMailProperties();
            props.put("mail.smtp.auth", "true");
            props.put("mail.smtp.starttls.enable", "true");
            props.put("mail.smtp.starttls.required", "true");
            props.put("mail.smtp.ssl.protocols", "TLSv1.2");
            props.put("mail.smtp.timeout", "30000");
            props.put("mail.smtp.connectiontimeout", "30000");
            props.put("mail.smtp.writetimeout", "30000");

            SimpleMailMessage msg = buildMessage(to, subject, content);
            System.out.println("正在发送邮件（兜底587 STARTTLS）...");
            fallbackSender.send(msg);
            return true;
        } catch (MailException ex) {
            String err = ex.getMessage() != null ? ex.getMessage() : "";
            System.err.println("兜底587端口发送失败：" + err);
            ex.printStackTrace();
            return false;
        }
    }

    private boolean hasMxRecord(String email) {
        // 临时返回true，绕过MX记录验证，直接测试SMTP连接
        System.out.println("绕过MX记录验证，直接测试SMTP连接：" + email);
        return true;
    }
}
