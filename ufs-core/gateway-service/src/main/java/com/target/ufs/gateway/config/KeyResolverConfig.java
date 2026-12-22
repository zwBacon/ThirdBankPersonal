package com.target.ufs.gateway.config;

import com.target.ufs.gateway.util.IpUtils;
import com.target.ufs.common.core.constant.HeaderConstants;
import org.springframework.cloud.gateway.filter.ratelimit.KeyResolver;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import reactor.core.publisher.Mono;

/**
 * 限流 KeyResolver 配置。
 *
 * <p>提供三个维度的 {@link KeyResolver}，由路由配置通过 SpEL
 * {@code key-resolver: "#{@ipKeyResolver}"} 引用：</p>
 * <ul>
 *     <li>{@code ipKeyResolver}：按客户端真实 IP（<b>默认维度</b>，带 {@link Primary}）；</li>
 *     <li>{@code userKeyResolver}：按 {@code X-User-Id}；</li>
 *     <li>{@code pathKeyResolver}：按请求路径。</li>
 * </ul>
 *
 * <p>{@code ipKeyResolver} 被标记为 {@link Primary}，作为
 * {@code RequestRateLimiterGatewayFilterFactory} 自动装配时的默认 KeyResolver，
 * 避免 Spring 在三个候选 Bean 中无法抉择导致启动失败。
 * 路由配置中仍可通过 {@code key-resolver: "#{@userKeyResolver}"} 等方式覆盖默认行为。</p>
 *
 * @author ufs-core
 * @version 1.0.0
 */
@Configuration(proxyBeanMethods = false)
public class KeyResolverConfig {

    /**
     * 按客户端 IP 限流（默认维度）。
     *
     * @return KeyResolver
     */
    @Bean
    @Primary
    public KeyResolver ipKeyResolver() {
        return exchange -> Mono.just(IpUtils.getClientIp(exchange.getRequest()));
    }

    /**
     * 按用户 ID 限流，未登录回退 IP。
     *
     * @return KeyResolver
     */
    @Bean
    public KeyResolver userKeyResolver() {
        return exchange -> {
            String userId = exchange.getRequest().getHeaders().getFirst(HeaderConstants.X_USER_ID);
            if (userId == null || userId.isBlank()) {
                return Mono.just(IpUtils.getClientIp(exchange.getRequest()));
            }
            return Mono.just(userId);
        };
    }

    /**
     * 按请求路径限流。
     *
     * @return KeyResolver
     */
    @Bean
    public KeyResolver pathKeyResolver() {
        return exchange -> Mono.just(exchange.getRequest().getURI().getPath());
    }
}
