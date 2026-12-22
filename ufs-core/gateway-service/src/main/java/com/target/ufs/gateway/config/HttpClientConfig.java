package com.target.ufs.gateway.config;

import com.target.ufs.gateway.config.properties.GatewayBizProperties;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.cloud.gateway.config.HttpClientProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;

import java.time.Duration;

/**
 * Gateway HTTP 客户端超时配置。
 *
 * <p>职责：将 {@link GatewayBizProperties.Timeout} 中的 {@code connect-ms} / {@code response-ms}
 * 编程式注入 Gateway 的 {@link HttpClientProperties}，作为网关超时的唯一来源。</p>
 *
 * <p><b>为什么用编程式而不是 yml</b>：文档要求“超时唯一来源 + 禁止手写两份配置”。
 * yml 中的 {@code spring.cloud.gateway.httpclient.*} 与 {@code gateway.biz.timeout.*}
 * 若同时存在，一旦数值不同就会出现“改了一份另一份不生效”的隐性 bug。
 * 通过 {@code @Primary HttpClientProperties} 覆盖自动配置的默认实例，
 * 代码只认 {@code gateway.biz.timeout}，彻底消除双份配置。</p>
 *
 * <p>格式要求（Spring Cloud Gateway 4.x）：</p>
 * <ul>
 *     <li>{@code connectTimeout}：毫秒整数；</li>
 *     <li>{@code responseTimeout}：{@link Duration}，必须带单位（4.0.0 起无单位会被忽略）。</li>
 * </ul>
 *
 * @author ufs-core
 * @version 1.0.0
 */
@Configuration(proxyBeanMethods = false)
@RequiredArgsConstructor
@ConditionalOnProperty(prefix = "gateway.biz.timeout", name = "connect-ms", matchIfMissing = true)
public class HttpClientConfig {

    private final GatewayBizProperties gatewayBizProperties;

    /**
     * 覆盖 Gateway 自动配置的 HttpClientProperties。
     *
     * @return 携带业务超时值的 HttpClientProperties
     */
    @Bean
    @Primary
    public HttpClientProperties gatewayHttpClientProperties() {
        GatewayBizProperties.Timeout timeout = gatewayBizProperties.getTimeout();
        HttpClientProperties properties = new HttpClientProperties();
        properties.setConnectTimeout(timeout.getConnectMs());
        properties.setResponseTimeout(Duration.ofMillis(timeout.getResponseMs()));
        return properties;
    }
}
