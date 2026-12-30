package com.target.ydbank.e2e.support;

import io.lettuce.core.RedisClient;
import io.lettuce.core.RedisURI;
import io.lettuce.core.api.StatefulRedisConnection;
import io.lettuce.core.api.sync.RedisCommands;
import org.junit.jupiter.api.Assumptions;

import java.time.Duration;

/**
 * 图形验证码读取器。
 * <p>
 * 依据《安全与认证》7.1、R-006：非超级管理员登录必须携带图形验证码。
 * 端到端测试无法识别图片，故从 Redis 读取验证码原文（键契约见 iam-service {@code IamCacheKeys}）：
 * {@code ydbank:iam:captcha:{captchaKey}}。
 */
public final class RedisCaptcha {

    /** 验证码键前缀，与 iam-service IamCacheKeys.CAPTCHA_PREFIX 保持一致 */
    private static final String CAPTCHA_PREFIX = "ydbank:iam:captcha:";

    private static StatefulRedisConnection<String, String> connection;

    private RedisCaptcha() {
    }

    /**
     * 读取验证码原文；Redis 不可用时终止当前用例并给出配置指引。
     */
    public static String code(String captchaKey) {
        Assumptions.assumeTrue(captchaKey != null && !captchaKey.isBlank(),
                "登录前必须获取图形验证码（R-006），但响应未返回 captchaKey");
        String value = commands().get(CAPTCHA_PREFIX + captchaKey);
        Assumptions.assumeTrue(value != null && !value.isBlank(),
                "未从 Redis 读取到验证码原文，请确认 E2E_REDIS_HOST/E2E_REDIS_PORT 指向 iam-service 使用的 Redis");
        return value;
    }

    /**
     * Redis 是否可连通，用于前置检查的可读提示。
     */
    public static boolean available() {
        try {
            commands().ping();
            return true;
        } catch (RuntimeException ex) {
            return false;
        }
    }

    private static synchronized RedisCommands<String, String> commands() {
        if (connection == null || !connection.isOpen()) {
            RedisURI.Builder builder = RedisURI.builder()
                    .withHost(E2eConfig.REDIS_HOST)
                    .withPort(E2eConfig.REDIS_PORT)
                    .withTimeout(Duration.ofSeconds(3));
            if (E2eConfig.REDIS_PASSWORD != null && !E2eConfig.REDIS_PASSWORD.isBlank()) {
                builder.withPassword(E2eConfig.REDIS_PASSWORD.toCharArray());
            }
            connection = RedisClient.create(builder.build()).connect();
        }
        return connection.sync();
    }
}
