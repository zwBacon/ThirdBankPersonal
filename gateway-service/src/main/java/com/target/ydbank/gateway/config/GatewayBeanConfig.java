package com.target.ydbank.gateway.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.connection.ReactiveRedisConnectionFactory;
import org.springframework.data.redis.listener.ReactiveRedisMessageListenerContainer;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

import java.util.concurrent.ThreadPoolExecutor;

/**
 * 网关基础 Bean 配置。
 */
@Configuration
public class GatewayBeanConfig {

    /**
     * 访问日志写库线程池：WebFlux 事件循环禁止执行阻塞写库，
     * 队列满时直接丢弃并告警，保证网关不因日志积压阻塞业务流量。
     */
    @Bean(name = "gatewayAccessLogExecutor", destroyMethod = "shutdown")
    public ThreadPoolTaskExecutor gatewayAccessLogExecutor() {
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        executor.setCorePoolSize(2);
        executor.setMaxPoolSize(4);
        executor.setQueueCapacity(2000);
        executor.setThreadNamePrefix("gw-access-log-");
        executor.setRejectedExecutionHandler(new ThreadPoolExecutor.AbortPolicy());
        executor.initialize();
        return executor;
    }

    /**
     * 权限版本发布订阅监听容器，用于接收授权变更通知并失效本地缓存。
     */
    @Bean(name = "permissionMessageListenerContainer", destroyMethod = "destroy")
    public ReactiveRedisMessageListenerContainer permissionMessageListenerContainer(
            ReactiveRedisConnectionFactory connectionFactory) {
        return new ReactiveRedisMessageListenerContainer(connectionFactory);
    }
}
