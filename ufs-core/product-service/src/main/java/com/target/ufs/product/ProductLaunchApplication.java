package com.target.ufs.product;

import com.target.ufs.product.config.properties.ProductBizProperties;
import com.target.ufs.product.config.properties.ProductCacheProperties;
import lombok.extern.slf4j.Slf4j;
import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.transaction.annotation.EnableTransactionManagement;

@Slf4j
@SpringBootApplication
@EnableTransactionManagement
@EnableScheduling
@EnableAsync
@EnableDiscoveryClient
@EnableConfigurationProperties({ProductBizProperties.class, ProductCacheProperties.class})
@MapperScan(basePackages = "com.target.ufs.product.mapper")
public class ProductLaunchApplication {

    public static void main(String[] args) {
        SpringApplication.run(ProductLaunchApplication.class, args);

        log.info("========================================");
        log.info("产品中心 (Product Core) 启动成功!");
        log.info("当前环境: {}", System.getProperty("spring.profiles.active", "default"));
        log.info("========================================");
    }
}