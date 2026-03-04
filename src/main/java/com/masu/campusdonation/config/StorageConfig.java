package com.masu.campusdonation.config;

import com.masu.campusdonation.service.LocalStorageService;
import com.masu.campusdonation.service.OssStorageService;
import com.masu.campusdonation.service.StorageService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.Optional;

@Configuration
public class StorageConfig {

    @Autowired
    private UploadProperties uploadProperties;

    @Bean
    public StorageService storageService(LocalStorageService localStorageService,
                                         @Autowired(required = false) OssStorageService ossStorageService) {
        String type = uploadProperties.getStorage();
        if ("oss".equalsIgnoreCase(type) && ossStorageService != null) {
            return ossStorageService;
        }
        return localStorageService;
    }
}

