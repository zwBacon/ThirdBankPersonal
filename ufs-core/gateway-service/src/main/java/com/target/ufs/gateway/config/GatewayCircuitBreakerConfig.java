package com.target.ufs.gateway.config;

import com.target.ufs.gateway.config.properties.GatewayBizProperties;
import io.github.resilience4j.circuitbreaker.CircuitBreakerConfig;
import io.github.resilience4j.timelimiter.TimeLimiterConfig;
import lombok.RequiredArgsConstructor;
import org.springframework.cloud.circuitbreaker.resilience4j.ReactiveResilience4JCircuitBreakerFactory;
import org.springframework.cloud.circuitbreaker.resilience4j.Resilience4JConfigBuilder;
import org.springframework.cloud.client.circuitbreaker.Customizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Duration;

/**
 * Resilience4j 熔断全局配置。
 *
 * <p>职责：从 {@link GatewayBizProperties.CircuitBreaker} 读取阈值，
 * 构建 {@link Customizer} 覆盖 {@link ReactiveResilience4JCircuitBreakerFactory}
 * 的默认配置，使 Nacos 路由中的 {@code CircuitBreaker} 过滤器统一生效。</p>
 *
 * <p>配置映射：</p>
 * <ul>
 *     <li>{@code failure-rate-threshold} → {@link CircuitBreakerConfig#getFailureRateThreshold()}</li>
 *     <li>{@code sliding-window-size} → {@link CircuitBreakerConfig#getSlidingWindowSize()}</li>
 *     <li>{@code wait-duration-seconds} → {@link CircuitBreakerConfig#getWaitDurationInOpenState()}</li>
 * </ul>
 *
 * <p>TimeLimiter 使用与网关响应超时相同的值，避免“熔断器超时先于 HTTP 超时触发”
 * 造成误判；二者都来自 {@code gateway.biz.timeout}，保持单一来源。</p>
 *
 * <p><b>类名说明</b>：本类原名为 {@code CircuitBreakerConfig}，
 * 与 Resilience4j 的 {@link CircuitBreakerConfig} 同名，导致无法 import。
 * 现重命名为 {@code GatewayCircuitBreakerConfig}，符合“功能 + Config”命名规范。</p>
 *
 * @author ufs-core
 * @version 1.0.0
 */
@Configuration(proxyBeanMethods = false)
@RequiredArgsConstructor
public class GatewayCircuitBreakerConfig {

    private final GatewayBizProperties gatewayBizProperties;

    /**
     * 全局熔断配置定制器。
     *
     * @return Customizer
     */
    @Bean
    public Customizer<ReactiveResilience4JCircuitBreakerFactory> gatewayCircuitBreakerCustomizer() {
        GatewayBizProperties.CircuitBreaker cb = gatewayBizProperties.getCircuitBreaker();
        GatewayBizProperties.Timeout timeout = gatewayBizProperties.getTimeout();

        return factory -> factory.configureDefault(id -> new Resilience4JConfigBuilder(id)
                .circuitBreakerConfig(CircuitBreakerConfig.custom()
                        .failureRateThreshold(cb.getFailureRateThreshold())
                        .slidingWindowSize(cb.getSlidingWindowSize())
                        .waitDurationInOpenState(Duration.ofSeconds(cb.getWaitDurationSeconds()))
                        .build())
                .timeLimiterConfig(TimeLimiterConfig.custom()
                        .timeoutDuration(Duration.ofMillis(timeout.getResponseMs()))
                        .build())
                .build());
    }
}
