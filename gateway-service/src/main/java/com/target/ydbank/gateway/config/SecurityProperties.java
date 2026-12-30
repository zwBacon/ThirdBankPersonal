package com.target.ydbank.gateway.config;

import jakarta.annotation.PostConstruct;
import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

/**
 * 安全密钥配置，来源 Nacos 配置中心或环境变量，禁止在代码库中固化。
 * 密钥在启动时即校验，缺失或过短直接启动失败。
 */
@Component
@Data
@ConfigurationProperties(prefix = "ydbank.security")
public class SecurityProperties {

    /** accessToken 签名密钥：与 iam-service 共用 */
    private Jwt jwt = new Jwt();

    /** 用户上下文签名配置：网关签发、下游校验 */
    private Context context = new Context();

    @PostConstruct
    void validate() {
        requireSecret(jwt.getSecret(), "ydbank.security.jwt.secret", "JWT_SECRET");
        requireSecret(context.getSecret(), "ydbank.security.context.secret", "CONTEXT_SECRET");
    }

    private static void requireSecret(String secret, String key, String envName) {
        if (!StringUtils.hasText(secret) || secret.getBytes(java.nio.charset.StandardCharsets.UTF_8).length < 32) {
            throw new IllegalStateException("缺少配置 " + key + "：须为不少于 32 字节的密钥，可由环境变量 " + envName + " 提供");
        }
    }

    @Data
    public static class Jwt {

        /** HMAC-SHA256 密钥，长度不小于 32 字节 */
        private String secret;
    }

    @Data
    public static class Context {

        /** 用户上下文签名密钥，长度不小于 32 字节 */
        private String secret;
    }
}
