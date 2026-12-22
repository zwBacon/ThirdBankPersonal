package com.target.ufs.gateway.config;

import io.micrometer.core.instrument.MeterRegistry;
import org.springframework.boot.actuate.autoconfigure.metrics.MeterRegistryCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;

/**
 * Micrometer Tracing + Brave 配置。
 *
 * <p>职责：</p>
 * <ul>
 *     <li>Micrometer Tracing 的 {@code Tracer} / {@code ObservationRegistry} / MDC 注入
 *         由 Spring Boot 自动配置完成（依赖 {@code micrometer-tracing-bridge-brave}），
 *         本类不做重复注册，避免 handler 冲突；</li>
 *     <li>为所有指标添加 {@code service} 公共标签，便于 Prometheus 按服务聚合；</li>
 *     <li>采样率通过 {@code management.tracing.sampling.probability} 配置
 *         （见 application.yml），开发 1.0，生产 0.1。</li>
 * </ul>
 *
 * <p>MDC 关键说明：Brave 的 {@code MDCScopeDecorator} 在 classpath 上时，
 * traceId 会自动注入 MDC，logback pattern 使用 {@code %X{traceId:-}} 即可输出，
 * 与产品中心 AuditLogAspect 读取的 {@code MDC.get("traceId")} 对齐。</p>
 *
 * @author ufs-core
 * @version 1.0.0
 */
@Configuration(proxyBeanMethods = false)
public class TracingConfig {

    private static final String APPLICATION_NAME_PROPERTY = "spring.application.name";
    private static final String DEFAULT_APPLICATION_NAME = "gateway-service";
    private static final String SERVICE_TAG_KEY = "service";

    @Bean
    public MeterRegistryCustomizer<MeterRegistry> gatewayMeterRegistryCustomizer(Environment environment) {
        String applicationName = environment.getProperty(APPLICATION_NAME_PROPERTY, DEFAULT_APPLICATION_NAME);
        return registry -> registry.config().commonTags(SERVICE_TAG_KEY, applicationName);
    }
}
