package com.target.ufs.product.config.properties;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * 缓存可调参数（B6 新增）。
 * <p>默认值与改造前一致；yml 可覆盖。</p>
 */
@Data
@ConfigurationProperties(prefix = "product.cache")
public class ProductCacheProperties {

    /** Caffeine 本地缓存 TTL（分钟） */
    private int caffeineTtlMinutes = 10;

    /** Caffeine 本地缓存最大条目数 */
    private int caffeineMaxSize = 1000;

    /** Redis 分布式缓存 TTL（小时） */
    private int redisTtlHours = 2;
}