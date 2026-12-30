package com.target.ydbank.report;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;

/**
 * 监管报送服务启动类。
 */
@SpringBootApplication(scanBasePackages = "com.target.ydbank")
@EnableDiscoveryClient
public class ReportApplication {

    public static void main(String[] args) {
        SpringApplication.run(ReportApplication.class, args);
    }
}
