package com.target.ufs.gateway.config;

import com.target.ufs.gateway.config.properties.CorsProperties;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.reactive.CorsWebFilter;
import org.springframework.web.cors.reactive.UrlBasedCorsConfigurationSource;
import org.springframework.web.util.pattern.PathPatternParser;

/**
 * CORS 统一配置。
 *
 * <p>职责：基于 {@link CorsProperties} 构建 {@link CorsWebFilter}，
 * 作为网关全局跨域处理的唯一入口；下游服务不再各自配 CORS。</p>
 *
 * <p>执行顺序：{@link CorsWebFilter} 默认 {@code Ordered.HIGHEST_PRECEDENCE}
 * （{@code Integer.MIN_VALUE}），位于所有 GlobalFilter 之前，
 * 预检 OPTIONS 请求在此短路，不会进入 {@code JwtAuthFilter}，
 * 符合文档执行顺序设计。</p>
 *
 * <p>说明：</p>
 * <ul>
 *     <li>{@link PathPatternParser} 是 WebFlux 默认路径解析器，显式传入避免默认构造器告警；</li>
 *     <li>本 Bean 存在时，Gateway 自动配置的 {@code GlobalCorsProperties} 不生效，
 *         因此 application.yml 中不需配置 {@code spring.cloud.gateway.globalcors}；</li>
 *     <li>生产环境 {@code allowed-origins} 必须精确域名（见 {@link CorsProperties} Javadoc）。</li>
 * </ul>
 *
 * @author ufs-core
 * @version 1.0.0
 */
@Configuration(proxyBeanMethods = false)
@RequiredArgsConstructor
public class CorsConfig {

    private final CorsProperties corsProperties;

    /**
     * 全局 CORS 过滤器。
     *
     * @return CorsWebFilter
     */
    @Bean
    public CorsWebFilter corsWebFilter() {
        CorsConfiguration config = new CorsConfiguration();
        config.setAllowedOrigins(corsProperties.getAllowedOrigins());
        config.setAllowedMethods(corsProperties.getAllowedMethods());
        config.setAllowedHeaders(corsProperties.getAllowedHeaders());
        config.setAllowCredentials(corsProperties.isAllowCredentials());
        config.setMaxAge(corsProperties.getMaxAge());

        UrlBasedCorsConfigurationSource source =
                new UrlBasedCorsConfigurationSource(new PathPatternParser());
        source.registerCorsConfiguration("/**", config);
        return new CorsWebFilter(source);
    }
}
