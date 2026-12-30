package com.target.ydbank.iam;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;
import org.springframework.cloud.openfeign.EnableFeignClients;

/**
 * 统一认证服务启动类：登录、令牌、密码、会话。
 */
@SpringBootApplication(scanBasePackages = "com.target.ydbank")
@EnableDiscoveryClient
@EnableFeignClients(basePackages = "com.target.ydbank.iam.feign")
public class IamApplication {

    public static void main(String[] args) {
        SpringApplication.run(IamApplication.class, args);
    }
}
