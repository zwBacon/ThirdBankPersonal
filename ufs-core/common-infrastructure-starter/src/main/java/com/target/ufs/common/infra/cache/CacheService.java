package com.target.ufs.common.infra.cache;

import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;
import java.util.HashMap;
import java.time.Duration;
import java.util.function.Supplier;

/**
 * 缓存门面（B7 新建，S4 落地）。
 *
 * <p><b>核心能力</b>：{@link #getOrLoad(String, Object, Supplier, Duration)} 读穿式加载；
 * 空值不缓存；key 生成规则 {@code cacheName + ":" + key}。</p>
 *
 * <p><b>用途</b>：需要“读穿式 + 空值不缓存 + 有 TTL 语义”的场景；简单场景优先用
 * {@code @Cacheable} 注解。</p>
 *
 * <p><b>装配方式</b>：由 {@code CommonInfrastructureAutoConfiguration.CacheConfiguration}
 * 通过 {@code @Bean} 创建。</p>
 *
 * @author ufs-core
 */
public class CacheService {

    private final CacheManager cacheManager;

    public CacheService(CacheManager cacheManager) {
        this.cacheManager = cacheManager;
    }

    /**
     * 读穿式加载：命中返回；未命中则执行 {@code loader}，非 null 结果写回缓存。
     *
     * @param cacheName 缓存名（须与缓存管理器已注册的名字匹配）
     * @param key       业务 key
     * @param loader    加载器（返回 null 时<b>不</b>写缓存）
     * @param ttl       预期 TTL（当前实现不主动使用，由底层缓存管理器统一控制；预留参数）
     * @param <T>       值类型
     * @return 缓存值或 loader 结果
     */
    @SuppressWarnings("unchecked")
    public <T> T getOrLoad(String cacheName, Object key, Supplier<T> loader, Duration ttl) {
        Cache cache = cacheManager.getCache(cacheName);
        if (cache == null) {
            return loader.get();
        }
        String effectiveKey = effectiveKey(cacheName, key);
        Cache.ValueWrapper wrapper = cache.get(effectiveKey);
        if (wrapper != null) {
            return (T) wrapper.get();
        }
        T value = loader.get();
        if (value != null) {
            cache.put(effectiveKey, value);
        }
        return value;
    }

    /**
     * 清除单 key。
     *
     * @param cacheName 缓存名
     * @param key       业务 key
     */
    public void evict(String cacheName, Object key) {
        Cache cache = cacheManager.getCache(cacheName);
        if (cache != null) {
            cache.evict(effectiveKey(cacheName, key));
        }
    }

    /**
     * 清空整个缓存名。
     *
     * @param cacheName 缓存名
     */
    public void evictAll(String cacheName) {
        Cache cache = cacheManager.getCache(cacheName);
        if (cache != null) {
            cache.clear();
        }
    }

     private String effectiveKey(String cacheName, Object key) {
       // - RedisCache 内部拼 "cacheName::key"（与 @Cacheable 默认规则一致）
        // - CaffeineCache 直接用 key（各 cacheName 独立实例，key 空间不冲突）
        return String.valueOf(key);
     }
}
