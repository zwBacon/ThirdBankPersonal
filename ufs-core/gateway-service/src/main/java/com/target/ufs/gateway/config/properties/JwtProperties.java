package com.target.ufs.gateway.config.properties;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/**
 * JWT 配置（{@code gateway.biz.jwt} 前缀）。
 *
 * <p>职责：集中管理 JWT 验签参数。</p>
 *
 * <p>🔴 安全红线：{@code secret} 必须从 Nacos Config 注入，禁止硬编码在代码或
 * 提交到仓库的 yml 中。默认值仅用于本地启动，生产环境必须覆盖。</p>
 *
 * @author ufs-core
 * @version 1.0.0
 */
@Data
@Validated
@ConfigurationProperties(prefix = "gateway.biz.jwt")
public class JwtProperties {

    /** JWT 签名密钥（HS256），生产环境从 Nacos Config 注入 */
    @NotBlank(message = "JWT secret 不能为空，必须从 Nacos Config 注入")
    private String secret;

    /** Token 有效期（秒） */
    private long expireSeconds = 7200L;

    /** 签发方 */
    private String issuer = "ufs-core";
}
