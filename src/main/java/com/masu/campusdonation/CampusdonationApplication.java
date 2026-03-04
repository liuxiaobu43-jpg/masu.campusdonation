package com.masu.campusdonation;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableAsync;

@SpringBootApplication
@EnableAsync  // 启用异步方法支持
public class CampusdonationApplication {

    public static void main(String[] args) {
        SpringApplication.run(CampusdonationApplication.class, args);
    }

}
