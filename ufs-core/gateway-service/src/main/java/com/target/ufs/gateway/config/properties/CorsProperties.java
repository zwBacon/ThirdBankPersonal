package com.target.ufs.gateway.config.properties;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import java.util.ArrayList;
import java.util.List;

/**
 * CORS 配置（{@code gateway.cors} 前缀）。
 *
 * <p>职责：统一管理跨域配置，作为网关 CORS 的唯一配置源。</p>
 *
 * <p>说明：批次 2 的 {@code CorsConfig} 将基于本配置构建 {@code CorsWebFilter}
 * （Order = Integer.MIN_VALUE）。为避免与 {@code spring.cloud.gateway.globalcors}
 * 双份配置，application.yml 中不启用 globalcors。</p>
 *
 * <p>🔴 安全要求：生产环境 {@code allowedOrigins} 必须精确指定域名，禁止 {@code *}。</p>
 *
 * @author ufs-core
 * @version 1.0.0
 */
@Data
@Validated
@ConfigurationProperties(prefix = "gateway.cors")
public class CorsProperties {

    /** 允许的来源（生产环境必须精确域名） */
    private List<String> allowedOrigins = new ArrayList<>();

    /** 允许的方法 */
    private List<String> allowedMethods = new ArrayList<>();

    /** 允许的 Header */
    private List<String> allowedHeaders = new ArrayList<>();

    /** 是否允许携带凭证 */
    private boolean allowCredentials = true;

    /** 预检结果缓存时长（秒） */
    private long maxAge = 3600L;
}
