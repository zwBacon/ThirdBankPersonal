package com.target.ufs.product.common.constants;

/**
 * Redis Key 前缀常量（B7）。
 *
 * <p>使用方式示例：</p>
 * <pre>{@code
 *   RLock lock = redissonClient.getLock(RedisKeyPrefix.lockQuota(quotaId));
 *   lock.lock();
 *   try { ... } finally { lock.unlock(); }
 * }</pre>
 *
 * <p>v2.0.0 变更：新增 {@link #RESERVE_CODE}（产品编码预占）/ {@link #IDEMPOTENCY}（幂等键）。</p>
 */
public final class RedisKeyPrefix {

    private RedisKeyPrefix() {}

    /** 额度操作锁前缀：{@code lock:product:quota:{quotaId}} */
    public static final String LOCK_QUOTA = "lock:product:quota:";

    /** 额度保存锁前缀：{@code lock:product:quota:save:{issueId}:{productId}} */
    public static final String LOCK_QUOTA_SAVE = "lock:product:quota:save:";

    /** 产品操作锁前缀：{@code lock:product:{productId}} */
    public static final String LOCK_PRODUCT = "lock:product:";

    /** v2.0.0 新增：产品编码预占前缀；v2.6 起 key 只含编码（与产品类型解耦） */
    public static final String RESERVE_CODE = "reserve:product:code:";

    /** v2.0.0 新增：幂等键前缀：{@code idempotency:{key}} */
    public static final String IDEMPOTENCY = "idempotency:";

    public static String lockQuota(Long quotaId) {
        return LOCK_QUOTA + quotaId;
    }

    public static String lockQuotaSave(Long issueId, Long productId) {
        return LOCK_QUOTA_SAVE + issueId + ":" + productId;
    }

    public static String lockProduct(Long productId) {
        return LOCK_PRODUCT + productId;
    }

    /**
     * v2.6：产品编码预占完整 key（{@code reserve:product:code:{productCode}}）。
     *
     * <p>不再按 productType 分桶：一次新建只预占一个编码，切换产品类型不影响已预占编码。</p>
     */
    public static String reserveCode(String productCode) {
        return RESERVE_CODE + productCode;
    }

    /** v2.0.0 新增：幂等键完整 key */
    public static String idempotency(String key) {
        return IDEMPOTENCY + key;
    }
}
