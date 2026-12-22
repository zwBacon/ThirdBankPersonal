package com.target.ufs.iam;

import lombok.extern.slf4j.Slf4j;
import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.transaction.annotation.EnableTransactionManagement;
import org.springframework.web.bind.annotation.CrossOrigin;

@Slf4j
@SpringBootApplication
@EnableTransactionManagement
@EnableScheduling
@EnableAsync
@EnableDiscoveryClient
@ComponentScan(basePackages = {"com.target.ufs", "com.ufs"})
@MapperScan(basePackages = "com.target.ufs.iam.mapper")
public class IamServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(IamServiceApplication.class, args);

        log.info("========================================");
        log.info("配置中心 (Config Center Service) 启动成功!");
        log.info("当前环境: {}", System.getProperty("spring.profiles.active", "default"));
        log.info("========================================");
    }
}