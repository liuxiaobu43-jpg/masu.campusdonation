package com.masu.campusdonation.service.impl;

import com.aliyuncs.CommonRequest;
import com.aliyuncs.CommonResponse;
import com.aliyuncs.DefaultAcsClient;
import com.aliyuncs.IAcsClient;
import com.aliyuncs.exceptions.ClientException;
import com.aliyuncs.profile.DefaultProfile;
import com.masu.campusdonation.service.SmsService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Primary;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import javax.annotation.PostConstruct;
import java.util.HashMap;
import java.util.Map;

/**
 * 基于阿里云短信(新版Dysmsapi)的真实实现。
 * 需要在配置文件中提供 accessKeyId/secret、signName、templateCode。
 */
@Primary
@Service
@Profile({"prod", "aliyun-sms", "default"})
public class AliyunSmsService implements SmsService {
    private static final Logger log = LoggerFactory.getLogger(AliyunSmsService.class);

    @Value("${sms.aliyun.access-key-id:}")
    private String accessKeyId;

    @Value("${sms.aliyun.access-key-secret:}")
    private String accessKeySecret;

    @Value("${sms.aliyun.sign-name:}")
    private String signName;

    @Value("${sms.aliyun.template-code:}")
    private String templateCode;

    @Value("${sms.aliyun.region-id:cn-hangzhou}")
    private String regionId;

    private IAcsClient client;

    @PostConstruct
    public void init() {
        if (StringUtils.hasText(accessKeyId) && StringUtils.hasText(accessKeySecret)) {
            DefaultProfile profile = DefaultProfile.getProfile(regionId, accessKeyId, accessKeySecret);
            client = new DefaultAcsClient(profile);
            log.info("[AliyunSms] Client initialized region={} sign={} template={}", regionId, signName, templateCode);
        } else {
            log.warn("[AliyunSms] accessKey 未配置，短信功能将不可用");
        }
    }

    @Override
    public boolean sendVerificationCode(String phone, String code) {
        if (client == null) {
            log.warn("[AliyunSms] client 未初始化，跳过发送 phone={} code={}", phone, code);
            return false;
        }
        if (!StringUtils.hasText(signName) || !StringUtils.hasText(templateCode)) {
            log.warn("[AliyunSms] signName/templateCode 未配置，跳过发送 phone={} code={}", phone, code);
            return false;
        }
        try {
            CommonRequest request = new CommonRequest();
            request.setSysMethod(com.aliyuncs.http.MethodType.POST);
            request.setSysDomain("dysmsapi.aliyuncs.com");
            request.setSysVersion("2017-05-25");
            request.setSysAction("SendSms");
            request.putQueryParameter("RegionId", regionId);
            request.putQueryParameter("PhoneNumbers", phone);
            request.putQueryParameter("SignName", signName);
            request.putQueryParameter("TemplateCode", templateCode);
            Map<String, String> params = new HashMap<>();
            params.put("code", code);
            request.putQueryParameter("TemplateParam", toJson(params));

            CommonResponse response = client.getCommonResponse(request);
            log.info("[AliyunSms] response: {}", response.getData());
            return response.getHttpStatus() == 200 && response.getData().contains("\"Code\":\"OK\"");
        } catch (ClientException e) {
            log.error("[AliyunSms] 发送失败 phone={} code={} err={}", phone, code, e.getMessage());
            return false;
        }
    }

    private String toJson(Map<String, String> map) {
        StringBuilder sb = new StringBuilder("{");
        boolean first = true;
        for (Map.Entry<String, String> entry : map.entrySet()) {
            if (!first) sb.append(',');
            sb.append('"').append(entry.getKey()).append('"').append(':')
                    .append('"').append(entry.getValue()).append('"');
            first = false;
        }
        sb.append('}');
        return sb.toString();
    }
}

