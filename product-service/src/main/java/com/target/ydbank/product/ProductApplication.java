package com.target.ydbank.product;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;
import org.springframework.cloud.openfeign.EnableFeignClients;

/**
 * 产品中心服务启动类。
 */
@SpringBootApplication(scanBasePackages = "com.target.ydbank")
@EnableDiscoveryClient
@EnableFeignClients(basePackages = "com.target.ydbank.product.feign")
public class ProductApplication {

    public static void main(String[] args) {
        SpringApplication.run(ProductApplication.class, args);
    }
}
