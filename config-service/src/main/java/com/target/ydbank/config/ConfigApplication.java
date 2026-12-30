package com.target.ydbank.config;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * 配置中心服务启动类：平台服务中心（组织权限 + 平台能力）。
 */
@SpringBootApplication(scanBasePackages = "com.target.ydbank")
@EnableDiscoveryClient
@EnableScheduling
public class ConfigApplication {

    public static void main(String[] args) {
        SpringApplication.run(ConfigApplication.class, args);
    }
}
