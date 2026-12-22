package com.target.ufs.common.infra.cache;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.Collections;
import java.util.List;

/**
 * 缓存配置（S4 starter 统一实现，D4 新增 {@link #caffeineCacheNames}）。
 *
 * <p>前缀：{@code common.cache.*}。</p>
 *
 * <p><b>{@link #caffeineCacheNames}</b>：</p>
 * <ul>
 *   <li><b>空</b>（默认）：只用 Redis（单层）</li>
 *   <li><b>非空</b>：这些缓存名走 Caffeine，其余走 Redis（两级）</li>
 * </ul>
 * <p>产品中心 S5 配 {@code caffeine-cache-names: [dict, template]} 保持原状（{@code product:detail} 走 Redis）。</p>
 *
 * @author ufs-core
 */
@Data
@ConfigurationProperties(prefix = "common.cache")
public class CacheProperties {

    /**
     * Caffeine TTL（分钟）。
     */
    private long caffeineTtlMinutes = 10;

    /**
     * Caffeine 最大条目数。
     */
    private long caffeineMaxSize = 1000;

    /**
     * Redis TTL（小时）。
     */
    private long redisTtlHours = 2;

    /**
     * 走 Caffeine 的缓存名清单（其余走 Redis）。
     * <p>空列表 = 全部走 Redis（单层）。</p>
     */
    private List<String> caffeineCacheNames = Collections.emptyList();

    /**
     * 按 cacheName 覆盖 TTL（小时）；未配置的走 {@link #redisTtlHours}。
     */
    private java.util.Map<String, Long> perCacheTtlHours = java.util.Map.of();
}
