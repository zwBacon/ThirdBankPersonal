package com.target.ufs.common.core.constant;

/**
 * 通用常量（C9，原产品中心 {@code ProductConstants} 拆分：仅通用部分）。
 *
 * <p><b>业务常量禁入本类</b>：{@code TABLE_*} 表名、{@code CacheNames}、{@code RedisKeyPrefix}、{@code FilePaths}
 * 等业务相关常量仍由各服务自持。</p>
 *
 * @author ufs-core
 */
public final class CommonConstants {

    private CommonConstants() {
        throw new UnsupportedOperationException("常量类禁止实例化");
    }

    // ==================== 响应 code ====================

    /** 成功 code（HTTP 语义层，{@code success=true}）。 */
    public static final String SUCCESS_CODE = "200";

    /** 失败 code（HTTP 语义层，{@code success=false}）。业务码在 {@code errorCode}。 */
    public static final String ERROR_CODE = "500";

    // ==================== 逻辑删除 ====================

    /** 未删除标记。 */
    public static final String LOGIC_NOT_DELETED = "0";

    /** 已删除标记。 */
    public static final String LOGIC_DELETED = "1";

    // ==================== 乐观锁 ====================

    /** 版本号初始值。 */
    public static final int INITIAL_VERSION = 1;

    // ==================== 审计字段名（MyBatis-Plus fill） ====================

    /** 创建人字段名。 */
    public static final String FIELD_CREATED_BY = "createdBy";

    /** 创建时间字段名。 */
    public static final String FIELD_CREATED_AT = "createdAt";

    /** 更新人字段名。 */
    public static final String FIELD_UPDATED_BY = "updatedBy";

    /** 更新时间字段名。 */
    public static final String FIELD_UPDATED_AT = "updatedAt";

    /** 逻辑删除字段名。 */
    public static final String FIELD_DELETED_FLAG = "deletedFlag";

    /** 乐观锁版本字段名。 */
    public static final String FIELD_VERSION = "version";
}
