package com.masu.campusdonation.service.impl;
import com.masu.campusdonation.service.SmsService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;
@Service
@Profile("mock")
public class MockSmsService implements SmsService {
    private static final Logger log = LoggerFactory.getLogger(MockSmsService.class);
    @Override
    public boolean sendVerificationCode(String phone, String code) {
        log.info("[MockSms] send sms code to phone={} code={} (only log)", phone, code);
        return true;
    }
}
