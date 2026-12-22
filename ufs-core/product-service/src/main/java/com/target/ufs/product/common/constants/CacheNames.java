package com.target.ufs.product.common.constants;

/**
 * 缓存名称常量（B7）。
 * <p>编译期 String 常量，可直接用于 {@code @Cacheable} / {@code @CacheEvict} 的 value。</p>
 * <p>与 {@code CacheConfig} 中的 CacheManager 注册保持一致。</p>
 *
 * <p>v2.0.0 变更：新增 {@link #FEATURE_SET}（PRODUCT_BACKEND v2.0.1 §6.2）。</p>
 */
public final class CacheNames {

    private CacheNames() {}

    /** 产品详情缓存（Redis，key = productId） */
    public static final String PRODUCT_DETAIL = "product:detail";

    /** 字典项缓存（Caffeine，key = typeCode） */
    public static final String DICT = "dict";

    /** 产品模板缓存（Caffeine，key 由业务决定） */
    public static final String TEMPLATE = "template";

    /** v2.0.0 新增：特性集缓存（Redis，key = productId:setCode） */
    public static final String FEATURE_SET = "feature:set";
}
