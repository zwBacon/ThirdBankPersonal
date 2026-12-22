package com.target.ufs.gateway;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;

/**
 * 网关服务启动类。
 *
 * <p>职责：启动 Spring Cloud Gateway（WebFlux 响应式栈）应用，注册到 Nacos。</p>
 *
 * <p>说明：</p>
 * <ul>
 *     <li>{@code @ConfigurationPropertiesScan} 扫描
 *         {@code com.target.ufs.gateway.config.properties} 包下所有
 *         {@code @ConfigurationProperties} 类并注册为 Bean；</li>
 *     <li>严禁引入 spring-boot-starter-web，否则与 Gateway 冲突导致启动失败；</li>
 *     <li>网关无状态、不访问数据库、不承载业务逻辑。</li>
 * </ul>
 *
 * @author ufs-core
 * @version 1.0.0
 */
@SpringBootApplication
@EnableDiscoveryClient
@ConfigurationPropertiesScan("com.target.ufs.gateway.config.properties")
public class GatewayApplication {

    public static void main(String[] args) {
        SpringApplication.run(GatewayApplication.class, args);
    }
}
