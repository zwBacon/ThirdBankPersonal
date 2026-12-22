package com.target.ufs.product.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.target.ufs.product.common.constants.RedisKeyPrefix;
import com.target.ufs.product.config.properties.ProductBizProperties;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.context.request.RequestAttributes;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.util.concurrent.TimeUnit;

/**
 * 幂等键 AOP（v2.0.0 新增，PRODUCT_BACKEND v2.0.1 §3.13）。
 *
 * <p><b>契约</b>：</p>
 * <ul>
 *   <li>请求头：{@code Idempotency-Key: <UUID>}（前端注入）</li>
 *   <li>缓存介质：Redis；TTL 由 {@code product.biz.idempotency-ttl}（默认 300s）</li>
 *   <li>命中：返回首次响应 + <b>响应头 {@code Idempotent-Replayed: true}</b>（P0-3 裁决）</li>
 *   <li>缺失：正常执行业务（不报错、不防重）</li>
 *   <li>适用：{@link com.target.ufs.product.config.annotation.Idempotent @Idempotent} 标注的方法</li>
 * </ul>
 *
 * <p><b>注</b>：按契约原文 {@code objectMapper.readValue(cached, Object.class)} 反序列化。
 * 复杂返回类型可能需要 {@code TypeReference}，当前简化实现与契约示例保持一致；
 * 命中场景下前端拿到的响应结构与首次 {@code Result<T>} JSON 一致（Jackson 输出 {@code Result} 的字段）。</p>
 */
@Slf4j
@Aspect
@Component
@RequiredArgsConstructor
public class IdempotencyAspect {

    private static final String HEADER_IDEMPOTENCY_KEY = "Idempotency-Key";
    private static final String HEADER_REPLAYED = "Idempotent-Replayed";

    private final StringRedisTemplate redis;
    private final ObjectMapper objectMapper;
    private final ProductBizProperties props;

    @Around("@annotation(com.target.ufs.product.config.annotation.Idempotent)")
    public Object around(ProceedingJoinPoint pjp) throws Throwable {
        HttpServletRequest request = currentRequest();
        if (request == null) {
            return pjp.proceed();
        }

        String idempotencyKey = request.getHeader(HEADER_IDEMPOTENCY_KEY);
        if (!StringUtils.hasText(idempotencyKey)) {
            // 契约：缺失则正常执行（不防重、不报错）
            return pjp.proceed();
        }

        String redisKey = RedisKeyPrefix.idempotency(idempotencyKey);
        String cached = redis.opsForValue().get(redisKey);
        if (cached != null) {
            // P0-3：标记重放响应
            markReplayed();
            return objectMapper.readValue(cached, Object.class);
        }

        Object result = pjp.proceed();
        long ttlSeconds = props.getIdempotencyTtl();
        redis.opsForValue().set(redisKey, objectMapper.writeValueAsString(result),
                ttlSeconds, TimeUnit.SECONDS);
        return result;
    }

    /** 写响应头 {@code Idempotent-Replayed: true}（P0-3 裁决） */
    private void markReplayed() {
        RequestAttributes attrs = RequestContextHolder.getRequestAttributes();
        if (attrs instanceof ServletRequestAttributes sra) {
            sra.getResponse().setHeader(HEADER_REPLAYED, "true");
        }
    }

    private HttpServletRequest currentRequest() {
        RequestAttributes attrs = RequestContextHolder.getRequestAttributes();
        if (attrs instanceof ServletRequestAttributes sra) {
            return sra.getRequest();
        }
        return null;
    }
}
