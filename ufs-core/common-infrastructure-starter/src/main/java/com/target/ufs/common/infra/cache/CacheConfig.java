package com.target.ufs.common.infra.cache;

import com.github.benmanes.caffeine.cache.Caffeine;
import org.springframework.cache.CacheManager;
import org.springframework.cache.caffeine.CaffeineCacheManager;
import org.springframework.cache.support.CompositeCacheManager;
import org.springframework.data.redis.cache.RedisCacheConfiguration;
import org.springframework.data.redis.cache.RedisCacheManager;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.serializer.GenericJackson2JsonRedisSerializer;
import org.springframework.data.redis.serializer.RedisSerializationContext;
import org.springframework.data.redis.serializer.StringRedisSerializer;

import java.util.HashMap;
import java.time.Duration;
import java.util.Map;
import java.util.concurrent.TimeUnit;

/**
 * 缓存管理器工厂（S4 starter 统一实现，D4）。
 *
 * <p><b>策略</b>：</p>
 * <ul>
 *   <li>{@link CacheProperties#getCaffeineCacheNames()} <b>空</b> → 单层 Redis</li>
 *   <li><b>非空</b> → {@link CompositeCacheManager}：指定名走 Caffeine，其余兜底 Redis</li>
 * </ul>
 *
 * <p><b>不硬编码缓存名</b>（M5 / 2.3 要求）：走 Caffeine 的名字全部由配置提供。</p>
 *
 * @author ufs-core
 */
public final class CacheConfig {

    private CacheConfig() {
        throw new UnsupportedOperationException("配置工厂类禁止实例化");
    }

    /**
     * 构建 {@link CacheManager}。
     *
     * @param factory Redis 连接工厂
     * @param props   缓存配置
     * @return {@link RedisCacheManager} 或 {@link CompositeCacheManager}
     */
    public static CacheManager buildCacheManager(RedisConnectionFactory factory, CacheProperties props) {
        RedisCacheManager redis = buildRedis(factory, props);
        if (props.getCaffeineCacheNames() == null || props.getCaffeineCacheNames().isEmpty()) {
            return redis;
        }
        CaffeineCacheManager caffeine = buildCaffeine(props);
        CompositeCacheManager composite = new CompositeCacheManager(caffeine, redis);
        composite.setFallbackToNoOpCache(false);
        return composite;
    }

    private static CaffeineCacheManager buildCaffeine(CacheProperties props) {
        CaffeineCacheManager m = new CaffeineCacheManager();
        m.setCacheNames(props.getCaffeineCacheNames());
        m.setCaffeine(Caffeine.newBuilder()
            .expireAfterWrite(props.getCaffeineTtlMinutes(), TimeUnit.MINUTES)
            .maximumSize(props.getCaffeineMaxSize()));
        return m;
    }

    private static RedisCacheManager buildRedis(RedisConnectionFactory factory, CacheProperties props) {
        GenericJackson2JsonRedisSerializer jsonSerializer = new GenericJackson2JsonRedisSerializer();
        RedisCacheConfiguration defaultConfig = RedisCacheConfiguration.defaultCacheConfig()
            .entryTtl(Duration.ofHours(props.getRedisTtlHours()))
            .serializeKeysWith(RedisSerializationContext.SerializationPair.fromSerializer(new StringRedisSerializer()))
            .serializeValuesWith(RedisSerializationContext.SerializationPair.fromSerializer(jsonSerializer))
            .disableCachingNullValues();
        // 按 cacheName 差异化 TTL（如 dict 30min / product:detail 2h）
        Map<String, RedisCacheConfiguration> perCache = new HashMap<>();
        if (props.getPerCacheTtlHours() != null) {
            props.getPerCacheTtlHours().forEach((name, hours) ->
                perCache.put(name, defaultConfig.entryTtl(Duration.ofHours(hours))));
        }
        return RedisCacheManager.builder(factory)
            .cacheDefaults(defaultConfig)
            .withInitialCacheConfigurations(perCache)
            .build();
    }
}
