package com.dsems;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * DSEMS – Document & SR Expiry Management System
 * Entry point của ứng dụng Spring Boot 3.
 *
 * @EnableAsync   : cho phép gửi email bất đồng bộ (không block Scheduler thread)
 * @EnableScheduling : bật Spring Scheduler cho 2 cron job kiểm tra hết hạn
 */
@SpringBootApplication
@EnableAsync
@EnableScheduling
@org.springframework.cache.annotation.EnableCaching
public class DsEmsApplication {

    public static void main(String[] args) {
        SpringApplication.run(DsEmsApplication.class, args);
    }
}
