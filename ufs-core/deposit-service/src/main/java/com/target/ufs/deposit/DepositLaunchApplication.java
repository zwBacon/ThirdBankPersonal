package com.target.ufs.deposit;

import lombok.extern.slf4j.Slf4j;
import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.domain.EntityScan;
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
@MapperScan(basePackages = "com.target.ufs.deposit.mapper")
public class DepositLaunchApplication {

    public static void main(String[] args) {
        SpringApplication.run(DepositLaunchApplication.class, args);

        log.info("========================================");
        log.info("存款中心 (Deposit Core) 启动成功!");
        log.info("当前环境: {}", System.getProperty("spring.profiles.active", "default"));
        log.info("========================================");
    }
}