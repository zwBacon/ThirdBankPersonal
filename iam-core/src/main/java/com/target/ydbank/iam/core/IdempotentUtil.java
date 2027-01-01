package com.target.ydbank.iam.core;

import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;

import java.time.Duration;

/**
 * 幂等键校验工具。
 * <p>
 * 写操作必须携带幂等键，服务端先经 Redis 抢占键位，最终以业务表唯一索引兜底。
 */
@Slf4j
public final class IdempotentUtil {

    private static final String KEY_PREFIX = "ydbank:idempotent:";

    /** 默认幂等有效窗口 */
    public static final Duration DEFAULT_TTL = Duration.ofMinutes(10);

    private IdempotentUtil() {
    }

    /**
     * 校验幂等键，重复提交抛出 {@link ErrorCode#IDEMPOTENT_CONFLICT}。
     */
    public static void check(StringRedisTemplate redisTemplate, String bizType, String idempotentKey) {
        check(redisTemplate, bizType, idempotentKey, DEFAULT_TTL);
    }

    public static void check(StringRedisTemplate redisTemplate, String bizType, String idempotentKey, Duration ttl) {
        if (!tryAcquire(redisTemplate, bizType, idempotentKey, ttl)) {
            throw new BizException(ErrorCode.IDEMPOTENT_CONFLICT);
        }
    }

    /**
     * 尝试抢占幂等键。
     *
     * @return true 首次提交；false 重复提交
     */
    public static boolean tryAcquire(StringRedisTemplate redisTemplate, String bizType, String idempotentKey,
                                     Duration ttl) {
        if (redisTemplate == null) {
            throw new BizException(ErrorCode.SYSTEM_ERROR, "幂等组件未就绪");
        }
        if (bizType == null || bizType.isBlank()) {
            log.info("bizType is empty:{}", bizType);
            throw new BizException(ErrorCode.PARAM_MISSING, "bizType 不能为空");
        }
        if (idempotentKey == null || idempotentKey.isBlank()) {
            log.info("idempotentKey is empty:{}", idempotentKey);
            throw new BizException(ErrorCode.PARAM_MISSING, "幂等键不能为空");
        }
        Duration expire = (ttl == null || ttl.isZero() || ttl.isNegative()) ? DEFAULT_TTL : ttl;
        Boolean acquired = redisTemplate.opsForValue()
                .setIfAbsent(buildKey(bizType, idempotentKey), "1", expire);
        return Boolean.TRUE.equals(acquired);
    }

    /**
     * 释放幂等键，仅用于业务明确失败需要允许重试的场景。
     */
    public static void release(StringRedisTemplate redisTemplate, String bizType, String idempotentKey) {
        if (redisTemplate == null || bizType == null || bizType.isBlank()
                || idempotentKey == null || idempotentKey.isBlank()) {
            return;
        }
        redisTemplate.delete(buildKey(bizType, idempotentKey));
    }

    private static String buildKey(String bizType, String idempotentKey) {
        return KEY_PREFIX + bizType + ":" + idempotentKey;
    }
}
