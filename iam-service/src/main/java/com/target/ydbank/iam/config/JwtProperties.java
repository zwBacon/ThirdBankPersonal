package com.target.ydbank.iam.config;

import jakarta.annotation.PostConstruct;
import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.nio.charset.StandardCharsets;
import java.time.Duration;

/**
 * 令牌配置，来源 Nacos 配置中心或环境变量，禁止在代码库中固化密钥。
 * <p>
 * 依据《安全与认证》7.3：accessToken 30 分钟，refreshToken 7 天；
 * 签名密钥与 gateway-service 共用，启动时即校验，缺失或过短直接启动失败。
 */
@Component
@Data
@ConfigurationProperties(prefix = "ydbank.security.jwt")
public class JwtProperties {

    /** HMAC-SHA256 签名密钥，长度不小于 32 字节 */
    private String secret;

    /** accessToken 有效期 */
    private Duration accessTokenTtl = Duration.ofMinutes(30);

    /** refreshToken 有效期，令牌存于 Redis */
    private Duration refreshTokenTtl = Duration.ofDays(7);

    /** 首登受限令牌有效期 */
    private Duration restrictedTokenTtl = Duration.ofMinutes(30);

    @PostConstruct
    void validate() {
        if (!StringUtils.hasText(secret) || secret.getBytes(StandardCharsets.UTF_8).length < 32) {
            throw new IllegalStateException(
                    "缺少配置 ydbank.security.jwt.secret：须为不少于 32 字节的密钥，可由环境变量 JWT_SECRET 提供");
        }
    }
}
